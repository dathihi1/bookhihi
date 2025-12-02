import axios from 'axios';

const API_BASE_URL = 'http://localhost:8888/api/v1';

const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
});

// Add token to requests if available
api.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

// Handle responses - DON'T auto-redirect on 401
// Let AuthContext handle authentication state
api.interceptors.response.use(
    (response) => response.data,
    (error) => {
        if (error.response?.status === 401) {
            console.warn('401 Unauthorized:', error.config?.url);
            // Don't clear token or redirect here
            // AuthContext will handle expired tokens
        }
        return Promise.reject(error);
    }
);

export default api;
