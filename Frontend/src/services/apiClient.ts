import axios, { AxiosError } from 'axios';
import type { ApiError } from '../types/common';

export const USE_MOCKS = import.meta.env.VITE_USE_MOCKS !== 'false';

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor — injects active Keycloak JWT token
apiClient.interceptors.request.use((config) => {
  const kcToken = localStorage.getItem('nexus_kc_token');
  if (kcToken) {
    config.headers.Authorization = `Bearer ${kcToken}`;
    return config;
  }
  const rawSession = localStorage.getItem('nexuc_session');
  if (rawSession) {
    try {
      const parsed = JSON.parse(rawSession);
      if (parsed?.token) {
        config.headers.Authorization = `Bearer ${parsed.token}`;
      }
    } catch {
      // Ignore malformed session storage
    }
  }
  return config;
});

// Response interceptor — normalizes backend & Circuit Breaker (503) errors
apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string; detail?: string }>) => {
    const status = error.response?.status ?? 0;
    const message =
      error.response?.data?.message ||
      error.response?.data?.detail ||
      error.message ||
      'An unexpected network error occurred.';

    const normalized: ApiError = {
      status,
      message,
      isServiceUnavailable: status === 503,
    };
    return Promise.reject(normalized);
  },
);

/** Small helper to simulate realistic latency in mock mode. */
export function mockDelay<T>(data: T, ms = 160): Promise<T> {
  return new Promise((resolve) => setTimeout(() => resolve(structuredClone(data)), ms));
}
