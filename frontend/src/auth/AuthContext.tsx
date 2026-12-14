import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { authApi, profileApi } from '../api';
import { ApiError, getToken, onUnauthorized, setToken } from '../api/client';
import { disablePush } from '../lib/push';
import { clearPendingReviews } from '../lib/offline';
import type { RegisterData, User } from '../types';

const USER_KEY = 'repetitio.user';

interface AuthContextValue {
  user: User | null;
  ready: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => Promise<void>;
  updateUser: (user: User) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function readCachedUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  // пользователь хранится и локально - так приложение открывается без интернета
  const [user, setUser] = useState<User | null>(() => (getToken() ? readCachedUser() : null));
  const [ready, setReady] = useState(() => !getToken() || readCachedUser() !== null);

  const updateUser = useCallback((value: User | null) => {
    setUser(value);
    if (value) {
      localStorage.setItem(USER_KEY, JSON.stringify(value));
    } else {
      localStorage.removeItem(USER_KEY);
    }
  }, []);

  const clearSession = useCallback(() => {
    setToken(null);
    updateUser(null);
  }, [updateUser]);

  useEffect(() => {
    onUnauthorized(clearSession);
    if (!getToken()) return;
    profileApi
      .get()
      .then(updateUser)
      .catch((error) => {
        if (error instanceof ApiError && error.status === 401) {
          clearSession();
        }
        // без сети остаёмся с сохранённым пользователем
      })
      .finally(() => setReady(true));
  }, [clearSession, updateUser]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password);
    setToken(response.token);
    updateUser(response.user);
  }, [updateUser]);

  const register = useCallback(async (data: RegisterData) => {
    const response = await authApi.register(data);
    setToken(response.token);
    updateUser(response.user);
  }, [updateUser]);

  const logout = useCallback(async () => {
    // на общем устройстве уведомления не должны приходить следующему пользователю
    await disablePush().catch(() => undefined);
    clearPendingReviews();
    if ('caches' in window) {
      await caches.delete('api-cache').catch(() => undefined);
    }
    clearSession();
  }, [clearSession]);

  return (
    <AuthContext.Provider value={{ user, ready, login, register, logout, updateUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return context;
}
