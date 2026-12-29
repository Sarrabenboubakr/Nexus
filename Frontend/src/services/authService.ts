// SIMULATED AUTHENTICATION SERVICE — user-service does not expose /auth/token yet.
// Replace implementation with real JWT login/register endpoints in Phase 6.
import type { AuthSession, ForgotPasswordPayload, LoginPayload, RegisterPayload } from '../types/auth';
import { mockUsers } from '../mocks/mockUsers';
import { mockDelay } from './apiClient';

const STORAGE_KEY = 'nexuc_session';

export const authService = {
  getStoredSession(): AuthSession | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as AuthSession;
    } catch {
      return null;
    }
  },

  async login(payload: LoginPayload): Promise<AuthSession> {
    if (!payload.email.includes('@')) {
      throw { status: 400, message: 'Please enter a valid email address.' };
    }
    if (payload.password.length < 6) {
      throw { status: 400, message: 'Password must be at least 6 characters.' };
    }

    const matched =
      mockUsers.find((u) => u.email.toLowerCase() === payload.email.toLowerCase()) ||
      mockUsers[0];

    const session: AuthSession = {
      token: `mock-jwt-${Date.now()}`,
      user: matched,
      expiresAt: new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString(),
    };

    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    return mockDelay(session, 300);
  },

  async register(payload: RegisterPayload): Promise<AuthSession> {
    const session: AuthSession = {
      token: `mock-jwt-${Date.now()}`,
      user: {
        id: `u-${crypto.randomUUID()}`,
        firstName: payload.firstName,
        lastName: payload.lastName,
        email: payload.email,
        phone: payload.phone,
        role: 'ADMIN',
        organizationId: 'org-atlas-001',
        organizationName: payload.organizationName,
        jobTitle: 'Workspace Owner',
        status: 'ACTIVE',
        createdAt: new Date().toISOString(),
      },
      expiresAt: new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString(),
    };

    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    return mockDelay(session, 350);
  },

  async forgotPassword(payload: ForgotPasswordPayload): Promise<{ message: string }> {
    return mockDelay(
      { message: `Password reset instructions sent to ${payload.email} (simulated).` },
      300,
    );
  },

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
  },
};
