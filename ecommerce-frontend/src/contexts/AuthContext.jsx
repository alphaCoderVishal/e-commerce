import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/services';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('rc_token'));
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('rc_user');
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  });
  const [isLoading, setIsLoading] = useState(Boolean(localStorage.getItem('rc_token')));

  const persistSession = useCallback((authResponse) => {
    localStorage.setItem('rc_token', authResponse.accessToken);
    localStorage.setItem('rc_user', JSON.stringify(authResponse.user));
    setToken(authResponse.accessToken);
    setUser(authResponse.user);
  }, []);

  const clearSession = useCallback(() => {
    localStorage.removeItem('rc_token');
    localStorage.removeItem('rc_user');
    setToken(null);
    setUser(null);
  }, []);

  const login = useCallback(
    async (email, password) => {
      const response = await authApi.login({ email, password });
      persistSession(response);
      return response;
    },
    [persistSession]
  );

  const register = useCallback(
    async (email, password, role = 'USER') => {
      const response = await authApi.register({ email, password, role });
      persistSession(response);
      return response;
    },
    [persistSession]
  );

  const refreshUser = useCallback(async () => {
    const profile = await authApi.me();
    setUser(profile);
    localStorage.setItem('rc_user', JSON.stringify(profile));
    return profile;
  }, []);

  useEffect(() => {
    if (!token) {
      setIsLoading(false);
      return;
    }

    let mounted = true;
    authApi
      .me()
      .then((profile) => {
        if (!mounted) return;
        setUser(profile);
        localStorage.setItem('rc_user', JSON.stringify(profile));
      })
      .catch(() => {
        if (!mounted) return;
        clearSession();
      })
      .finally(() => {
        if (!mounted) return;
        setIsLoading(false);
      });

    return () => {
      mounted = false;
    };
  }, [token, clearSession]);

  const value = useMemo(
    () => ({
      token,
      user,
      isLoading,
      isAuthenticated: Boolean(token),
      isAdmin: user?.role === 'ADMIN',
      login,
      register,
      logout: clearSession,
      refreshUser
    }),
    [token, user, isLoading, login, register, clearSession, refreshUser]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return context;
}
