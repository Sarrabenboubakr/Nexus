import React, { createContext, useContext, useMemo, useState } from 'react';
import { authService } from '../services/authService';
import type { AuthSession, ForgotPasswordPayload, LoginPayload, RegisterPayload } from '../types/auth';
import type { User } from '../types/user';

interface AuthContextValue {
  session: AuthSession | null;
  user: User | null;
  isAuthenticated: boolean;
  login: (payload: LoginPayload) => Promise<void>;
  register: (payload: RegisterPayload) => Promise<void>;
  forgotPassword: (payload: ForgotPasswordPayload) => Promise<string>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(() => authService.getStoredSession());

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      user: session?.user ?? null,
      isAuthenticated: Boolean(session?.token),
      async login(payload) {
        const next = await authService.login(payload);
        setSession(next);
      },
      async register(payload) {
        const next = await authService.register(payload);
        setSession(next);
      },
      async forgotPassword(payload) {
        const res = await authService.forgotPassword(payload);
        return res.message;
      },
      logout() {
        authService.logout();
        setSession(null);
      },
    }),
    [session],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
