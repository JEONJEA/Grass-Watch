import axios from 'axios';

const getBaseUrl = () => {
    if (typeof window !== 'undefined') {
        // 브라우저: 현재 접속한 서버의 호스트네임을 자동으로 감지하여 백엔드 8080 포트로 연결
        return `http://${window.location.hostname}:8080/api`;
    }
    // 서버사이드 렌더링(SSR): 환경변수 또는 localhost 폴백
    return `${process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'}/api`;
};

const api = axios.create({
    baseURL: getBaseUrl(),
});

api.interceptors.request.use((config) => {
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
