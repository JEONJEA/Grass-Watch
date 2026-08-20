import axios, { AxiosError } from 'axios';

const api = axios.create({});

export const AUTH_STATE_CHANGED_EVENT = 'grass-watch:auth-state-changed';

export const notifyAuthStateChanged = () => {
    if (typeof window !== 'undefined') {
        window.dispatchEvent(new Event(AUTH_STATE_CHANGED_EVENT));
    }
};

export type OAuthProvider = 'github' | 'google' | 'kakao';

export const getBackendUrl = () => {
    const configuredUrl = process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, '');
    if (configuredUrl) {
        return configuredUrl;
    }
    if (process.env.NODE_ENV === 'production') {
        return typeof window !== 'undefined' ? window.location.origin : 'http://backend:8080';
    }
    if (typeof window !== 'undefined') {
        return `${window.location.protocol}//${window.location.hostname}:8080`;
    }
    return 'http://localhost:8080';
};

api.interceptors.request.use((config) => {
    config.baseURL = typeof window !== 'undefined'
        ? '/api'
        : `${process.env.INTERNAL_API_URL || 'http://localhost:8080'}/api`;

    const token = typeof window !== 'undefined' ? sessionStorage.getItem('token') : null;
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

api.interceptors.response.use(
    (response) => response,
    (error: AxiosError) => {
        const isBrowser = typeof window !== 'undefined';
        const requestUrl = error.config?.url || '';
        const isAuthRequest = requestUrl.includes('/auth/login')
            || requestUrl.includes('/auth/signup')
            || requestUrl.includes('/auth/oauth2');
        const isLoginPage = isBrowser && window.location.pathname.startsWith('/login');

        if (isBrowser && error.response?.status === 401 && !isAuthRequest && !isLoginPage) {
            clearToken();
            window.sessionStorage.removeItem('userEmail');
            window.sessionStorage.removeItem('loginType');
            window.location.replace('/login');
        }
        return Promise.reject(error);
    },
);

export default api;

export const setToken = (token: unknown) => {
    if (typeof token !== 'string' || token.trim() === '') {
        throw new Error('The authentication response did not include a valid token.');
    }
    if (typeof window === 'undefined') {
        throw new Error('Authentication tokens can only be stored in the browser.');
    }
    window.sessionStorage.setItem('token', token);
    notifyAuthStateChanged();
};

export const clearToken = () => {
    if (typeof window !== 'undefined') {
        window.sessionStorage.removeItem('token');
        notifyAuthStateChanged();
    }
};

export const isAuthenticated = () => {
    return typeof window !== 'undefined' && !!sessionStorage.getItem('token');
};

interface ApiErrorBody {
    message?: string;
}

export const getApiErrorMessage = (error: unknown, fallback: string) => {
    if (axios.isAxiosError<ApiErrorBody>(error)) {
        return error.response?.data?.message || fallback;
    }
    return fallback;
};

export const getOAuthLoginUrl = (provider: OAuthProvider) => {
    const origin = typeof window !== 'undefined' ? window.location.origin : getBackendUrl();
    return `${origin}/oauth2/authorization/${provider}`;
};
