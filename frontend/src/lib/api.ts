import axios from 'axios';

const api = axios.create({});

export type OAuthProvider = 'github' | 'google' | 'kakao';

export const getBackendUrl = () => {
    const configuredUrl = process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, '');
    if (configuredUrl) {
        return configuredUrl;
    }
    if (process.env.NODE_ENV === 'production') {
        throw new Error('NEXT_PUBLIC_API_URL must be configured for production builds.');
    }
    if (typeof window !== 'undefined') {
        return `${window.location.protocol}//${window.location.hostname}:8080`;
    }
    return 'http://localhost:8080';
};

api.interceptors.request.use((config) => {
    // 매 요청마다 현재 브라우저의 호스트를 감지하여 백엔드 URL을 동적으로 결정
    config.baseURL = `${getBackendUrl()}/api`;

    const token = typeof window !== 'undefined' ? sessionStorage.getItem('token') : null;
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

export default api;

export const setToken = (token: unknown) => {
    if (typeof token !== 'string' || token.trim() === '') {
        throw new Error('The authentication response did not include a valid token.');
    }
    if (typeof window === 'undefined') {
        throw new Error('Authentication tokens can only be stored in the browser.');
    }
    window.sessionStorage.setItem('token', token);
};

export const clearToken = () => {
    if (typeof window !== 'undefined') {
        window.sessionStorage.removeItem('token');
    }
};

api.interceptors.response.use(
    (response) => response,
    (error) => {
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
            window.location.assign('/login');
        }

        return Promise.reject(error);
    }
);

export const isAuthenticated = () => {
    return typeof window !== 'undefined' && !!sessionStorage.getItem('token');
};

export const getOAuthLoginUrl = (provider: OAuthProvider) =>
    `${getBackendUrl()}/oauth2/authorization/${provider}`;
