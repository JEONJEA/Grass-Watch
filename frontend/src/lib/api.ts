import axios from 'axios';

const api = axios.create({});

api.interceptors.request.use((config) => {
    // 매 요청마다 현재 브라우저의 호스트를 감지하여 백엔드 URL을 동적으로 결정
    if (typeof window !== 'undefined') {
        config.baseURL = `http://${window.location.hostname}:8080/api`;
    } else {
        config.baseURL = `${process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'}/api`;
    }

    const token = typeof window !== 'undefined' ? sessionStorage.getItem('token') : null;
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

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
