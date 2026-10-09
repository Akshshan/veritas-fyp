import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const storedToken = localStorage.getItem('veritas_token');
    const storedUser = localStorage.getItem('veritas_user');

    if (storedToken && storedUser) {
      try {
        setToken(storedToken);
        setUser(JSON.parse(storedUser));
        // Verify token with backend
        api.get('/auth/me')
          .then((res) => {
            if (res?.data) {
              setUser(res.data);
              localStorage.setItem('veritas_user', JSON.stringify(res.data));
            }
          })
          .catch(() => {
            // If token invalid, clear
            localStorage.removeItem('veritas_token');
            localStorage.removeItem('veritas_user');
            setToken(null);
            setUser(null);
          })
          .finally(() => {
            setLoading(false);
          });
        return;
      } catch (e) {
        localStorage.removeItem('veritas_token');
        localStorage.removeItem('veritas_user');
      }
    }
    setLoading(false);
  }, []);

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    if (res?.data) {
      const { token: jwtToken, ...userData } = res.data;
      localStorage.setItem('veritas_token', jwtToken);
      localStorage.setItem('veritas_user', JSON.stringify(userData));
      setToken(jwtToken);
      setUser(userData);
      return userData;
    }
    throw new Error('Authentication response malformed');
  };

  const logout = async () => {
    try {
      if (token) {
        await api.post('/auth/logout', {});
      }
    } catch (e) {
      // Ignore network errors on logout
    } finally {
      localStorage.removeItem('veritas_token');
      localStorage.removeItem('veritas_user');
      setToken(null);
      setUser(null);
      window.location.href = '/login';
    }
  };

  const changePassword = async (currentPassword, newPassword) => {
    await api.post('/auth/change-password', { currentPassword, newPassword });
    if (user) {
      const updatedUser = { ...user, requiresPasswordChange: false };
      setUser(updatedUser);
      localStorage.setItem('veritas_user', JSON.stringify(updatedUser));
    }
  };

  const value = {
    user,
    token,
    loading,
    login,
    logout,
    changePassword,
    isAuthenticated: !!token && !!user,
    isAdmin: user?.role === 'ROLE_ADMIN',
    isInvestigator: user?.role === 'ROLE_INVESTIGATOR',
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

export default AuthContext;
