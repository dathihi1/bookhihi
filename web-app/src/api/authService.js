import api from './client';

const TOKEN_KEY = 'token';

export const authService = {
  // Login
  async login(username, password) {
    const response = await api.post('/identity/auth/login', { username, password });
    // Response: { code: 1000, result: { accessToken: "..." } }
    const token = response.result?.accessToken || response.result?.token;
    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
    }
    return response;
  },

  // Register
  async register(data) {
    return await api.post('/identity/users/registration', data);
  },

  // Get current user
  async getCurrentUser() {
    return await api.get('/identity/users/my-info');
  },

  // Logout
  logout() {
    localStorage.removeItem(TOKEN_KEY);
  },

  // Get token
  getToken() {
    return localStorage.getItem(TOKEN_KEY);
  },

  // Check if authenticated
  isAuthenticated() {
    return !!localStorage.getItem(TOKEN_KEY);
  },

  // Refresh token
  async refreshToken() {
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) {
      const response = await api.post('/identity/auth/refresh', { token });
      const newToken = response.result?.accessToken || response.result?.token;
      if (newToken) {
        localStorage.setItem(TOKEN_KEY, newToken);
      }
      return response;
    }
    return null;
  },

  // Change password
  async changePassword(oldPassword, newPassword) {
    return await api.post('/identity/users/change-password', {
      oldPassword,
      newPassword
    });
  }
};

export default authService;
