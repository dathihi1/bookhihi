import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { authService } from '../api/authService';

const AuthContext = createContext(null);

// Helper function to decode JWT token
function decodeToken(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload;
  } catch {
    return null;
  }
}

// Helper function to check if token is expired
function isTokenExpired(token) {
  const payload = decodeToken(token);
  if (!payload || !payload.exp) return true;
  return payload.exp * 1000 < Date.now();
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  // Initialize auth from stored token - decode locally without API call
  useEffect(() => {
    const token = authService.getToken();
    if (token && !isTokenExpired(token)) {
      const payload = decodeToken(token);
      if (payload) {
        setUser({
          username: payload.sub,
          id: payload.userId,
          roles: payload.scope,
        });
      }
    } else if (token) {
      // Token expired, clear it
      authService.logout();
    }
    setLoading(false);
  }, []);

  // Try to fetch full user info from API (optional, for profile data)
  const fetchUserInfo = useCallback(async () => {
    try {
      const response = await authService.getCurrentUser();
      if (response?.result) {
        setUser(prev => ({ ...prev, ...response.result }));
        return response.result;
      }
      return null;
    } catch (error) {
      console.warn('Failed to get user info:', error.message);
      // Don't logout - we still have valid token
      return null;
    }
  }, []);

  const login = async (username, password) => {
    try {
      const response = await authService.login(username, password);
      const token = response?.result?.accessToken || response?.result?.token;
      
      if (token) {
        // Decode token to get user info
        const payload = decodeToken(token);
        if (payload) {
          setUser({
            username: payload.sub,
            id: payload.userId,
            roles: payload.scope,
          });
          return { success: true, user: { username: payload.sub } };
        }
      }
      
      return { success: false, error: response?.message || 'Login failed' };
    } catch (error) {
      console.error('Login error:', error);
      const errorMessage = error.response?.data?.message || error.message || 'Login failed';
      return { success: false, error: errorMessage };
    }
  };

  const register = async (userData) => {
    try {
      const response = await authService.register(userData);
      return { success: true, data: response?.result };
    } catch (error) {
      console.error('Register error:', error);
      const errorMessage = error.response?.data?.message || error.message || 'Registration failed';
      return { success: false, error: errorMessage };
    }
  };

  const logout = useCallback(() => {
    authService.logout();
    setUser(null);
  }, []);

  // Check if current token is still valid
  const isTokenValid = useCallback(() => {
    const token = authService.getToken();
    return token && !isTokenExpired(token);
  }, []);

  const value = {
    user,
    loading,
    login,
    register,
    logout,
    isAuthenticated: !!user && isTokenValid(),
    refreshUser: fetchUserInfo,
    isTokenValid,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

export default AuthContext;
