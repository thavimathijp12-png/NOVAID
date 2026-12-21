import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  clearStoredAuth,
  getStoredSessionUser,
  getStoredToken,
  setStoredAuth,
} from '../api/axiosClient';
import { authService } from '../services/authService';
import { ROLES } from '../constants/domain';
import { isMockMode } from '../config/env';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getStoredSessionUser());
  const [token, setToken] = useState(() => getStoredToken());
  const [initializing, setInitializing] = useState(true);

  useEffect(() => {
    let active = true;
    const hydrateSession = async () => {
      const storedToken = getStoredToken();
      const storedUser = getStoredSessionUser();
      if (!storedToken || !storedUser) {
        clearStoredAuth();
        if (active) {
          setToken(null);
          setUser(null);
          setInitializing(false);
        }
        return;
      }

      if (isMockMode()) {
        if (active) {
          setToken(storedToken);
          setUser(storedUser);
          setInitializing(false);
        }
        return;
      }

      try {
        const freshUser = await authService.getCurrentUser();
        if (!active) return;
        setStoredAuth(storedToken, freshUser);
        setToken(storedToken);
        setUser(freshUser);
      } catch {
        clearStoredAuth();
        if (active) {
          setToken(null);
          setUser(null);
        }
      } finally {
        if (active) setInitializing(false);
      }
    };

    hydrateSession();
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    const handleUnauthorized = () => {
      clearStoredAuth();
      setToken(null);
      setUser(null);
    };
    window.addEventListener('novaid:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('novaid:unauthorized', handleUnauthorized);
  }, []);

  const login = useCallback(async (credentials) => {
    const data = await authService.login(credentials);
    setStoredAuth(data.token, data.user);
    setToken(data.token);
    setUser(data.user);
    return data.user;
  }, []);

  const register = useCallback(async (payload) => {
    const data = await authService.register(payload);
    setStoredAuth(data.token, data.user);
    setToken(data.token);
    setUser(data.user);
    return data.user;
  }, []);

  const logout = useCallback(() => {
    clearStoredAuth();
    setToken(null);
    setUser(null);
  }, []);

  const updateSessionUser = useCallback(
    (updatedUser) => {
      setUser(updatedUser);
      setStoredAuth(token, updatedUser);
    },
    [token]
  );

  const isAuthenticated = Boolean(token && user);
  const isAdmin = user?.role === ROLES.ADMIN;

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        initializing,
        isAuthenticated,
        isAdmin,
        login,
        register,
        logout,
        updateSessionUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
