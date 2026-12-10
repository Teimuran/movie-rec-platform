import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { authApi } from '../api/auth';
import { clearStoredSession, readStoredSession, storeSession } from '../api/client';
import type { AuthSession, LoginRequest, RegisterRequest, UserSummary } from '../types/api';

interface AuthContextValue {
  session: AuthSession | null;
  user: UserSummary | null;
  isAuthenticated: boolean;
  login: (payload: LoginRequest) => Promise<AuthSession>;
  register: (payload: RegisterRequest) => Promise<AuthSession>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(() => readStoredSession());

  useEffect(() => {
    const onExpired = () => setSession(null);
    window.addEventListener('movie-rec:auth-expired', onExpired);
    return () => window.removeEventListener('movie-rec:auth-expired', onExpired);
  }, []);

  const persist = useCallback((next: AuthSession) => {
    storeSession(next);
    setSession(next);
    return next;
  }, []);

  const login = useCallback(
    async (payload: LoginRequest) => persist(await authApi.login(payload)),
    [persist],
  );

  const register = useCallback(
    async (payload: RegisterRequest) => persist(await authApi.register(payload)),
    [persist],
  );

  const logout = useCallback(() => {
    clearStoredSession();
    setSession(null);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      user: session?.user ?? null,
      isAuthenticated: Boolean(session?.accessToken),
      login,
      register,
      logout,
    }),
    [session, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth должен использоваться внутри AuthProvider');
  }
  return context;
}
