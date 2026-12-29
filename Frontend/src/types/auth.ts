import type { User } from './user';

export interface AuthSession {
  token: string;
  user: User;
  expiresAt: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface RegisterPayload {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  organizationName: string;
  phone?: string;
}

export interface ForgotPasswordPayload {
  email: string;
}
