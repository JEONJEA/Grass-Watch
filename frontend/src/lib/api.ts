import axios, { AxiosError } from 'axios';

const api = axios.create({});

api.interceptors.request.use((config) => {
    if (typeof window !== 'undefined') {
        config.baseURL = '/api';
    } else {
        config.baseURL = `${process.env.INTERNAL_API_URL || 'http://localhost:8080'}/api`;
    }

    const token = typeof window !== 'undefined' ? sessionStorage.getItem('token') : null;
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

api.interceptors.response.use(
    (response) => response,
    (error: AxiosError) => {
        if (typeof window !== 'undefined' && error.response?.status === 401) {
            clearToken();
            sessionStorage.removeItem('userEmail');
            if (window.location.pathname !== '/login') {
                window.location.replace('/login');
            }
        }
        return Promise.reject(error);
    },
);

export default api;

export const setToken = (token: string) => {
    sessionStorage.setItem('token', token);
};

export const clearToken = () => {
    sessionStorage.removeItem('token');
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
