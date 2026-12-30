import axios, { AxiosError, type Method } from 'axios';

export interface DecodedJwt {
  preferred_username?: string;
  email?: string;
  iss?: string;
  exp?: number;
  realm_access?: { roles?: string[] };
  [key: string]: unknown;
}

export interface KeycloakSession {
  token: string;
  username: string;
  roles: string[];
  iss: string;
  exp?: number;
  decoded: DecodedJwt;
}

const TOKEN_STORAGE_KEY = 'nexus_kc_token';

export function decodeJwt(token: string): DecodedJwt | null {
  try {
    const parts = token.split('.');
    if (parts.length < 2) return null;
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    const json = decodeURIComponent(
      atob(padded)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join(''),
    );
    return JSON.parse(json) as DecodedJwt;
  } catch {
    return null;
  }
}

export function buildSessionFromToken(token: string): KeycloakSession | null {
  const decoded = decodeJwt(token);
  if (!decoded) return null;
  return {
    token,
    username: String(decoded.preferred_username ?? decoded.sub ?? 'user'),
    roles: Array.isArray(decoded.realm_access?.roles) ? decoded.realm_access!.roles : [],
    iss: String(decoded.iss ?? ''),
    exp: typeof decoded.exp === 'number' ? decoded.exp : undefined,
    decoded,
  };
}

export function getStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token: string | null): void {
  try {
    if (token) {
      localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch {
    // ignore storage quota errors
  }
}

export async function loginKeycloak(
  username: string,
  password: string,
  clientId = 'nexus-client',
): Promise<{ ok: boolean; session?: KeycloakSession; error?: string }> {
  try {
    const body = new URLSearchParams({
      grant_type: 'password',
      client_id: clientId,
      username,
      password,
    });
    const res = await axios.post<{ access_token?: string }>(
      '/auth/realms/nexus/protocol/openid-connect/token',
      body.toString(),
      {
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        timeout: 10000,
      },
    );
    const token = res.data?.access_token;
    if (!token) {
      return { ok: false, error: 'Aucun access_token retourné par Keycloak.' };
    }
    const session = buildSessionFromToken(token);
    if (!session) {
      return { ok: false, error: 'Impossible de décoder le JWT retourné.' };
    }
    return { ok: true, session };
  } catch (err) {
    const axErr = err as AxiosError<{ error_description?: string; error?: string }>;
    const msg =
      axErr.response?.data?.error_description ||
      axErr.response?.data?.error ||
      axErr.message ||
      'Erreur de connexion Keycloak (vérifie que le conteneur tourne sur :8180).';
    return { ok: false, error: msg };
  }
}

export interface LabCallResult<T = unknown> {
  id: string;
  cardKey?: string;
  ok: boolean;
  status: number;
  method: string;
  url: string;
  requestBody?: unknown;
  data: T | null;
  error?: string;
  durationMs: number;
  timestamp: string;
  label: string;
  authMode: string;
  tokenUsed?: string;
}

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json',
  },
});

export async function callLabApi<T = unknown>(options: {
  cardKey?: string;
  label: string;
  method: Method;
  url: string;
  data?: unknown;
  params?: Record<string, string | number | boolean | undefined>;
  token?: string | null;
  authMode?: string;
}): Promise<LabCallResult<T>> {
  const start = performance.now();
  const query = options.params
    ? Object.entries(options.params)
        .filter(([, v]) => v !== undefined && v !== '')
        .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
        .join('&')
    : '';
  const displayUrl = query ? `${options.url}?${query}` : options.url;

  const activeToken = options.token !== undefined ? options.token : getStoredToken();
  const headers: Record<string, string> = {};
  if (activeToken) {
    headers.Authorization = `Bearer ${activeToken}`;
  }
  const authMode =
    options.authMode ??
    (activeToken ? (decodeJwt(activeToken)?.preferred_username ?? 'JWT') : 'Anonyme');

  try {
    const res = await client.request<T>({
      method: options.method,
      url: options.url,
      data: options.data,
      params: options.params,
      headers,
    });
    return {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      cardKey: options.cardKey,
      ok: true,
      status: res.status,
      method: String(options.method).toUpperCase(),
      url: displayUrl,
      requestBody: options.data,
      data: res.data,
      durationMs: Math.round(performance.now() - start),
      timestamp: new Date().toLocaleTimeString(),
      label: options.label,
      authMode,
      tokenUsed: activeToken || undefined,
    };
  } catch (err) {
    const axErr = err as AxiosError<unknown>;
    const status = axErr.response?.status ?? 0;
    const responseData = axErr.response?.data;
    let message = axErr.message || 'Erreur réseau';
    if (status === 401) {
      message = '401 Unauthorized — Aucun jeton Bearer valide (connecte-toi avec sami ou admin).';
    } else if (status === 403) {
      message = '403 Forbidden — Rôle insuffisant (ex: DELETE réservé à ADMIN).';
    } else if (typeof responseData === 'string' && responseData.trim()) {
      message = responseData;
    } else if (responseData && typeof responseData === 'object') {
      const obj = responseData as Record<string, unknown>;
      message =
        (typeof obj.message === 'string' && obj.message) ||
        (typeof obj.detail === 'string' && obj.detail) ||
        (typeof obj.error === 'string' && obj.error) ||
        JSON.stringify(responseData);
    }
    return {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      cardKey: options.cardKey,
      ok: false,
      status,
      method: String(options.method).toUpperCase(),
      url: displayUrl,
      requestBody: options.data,
      data: (responseData as T) ?? null,
      error: message,
      durationMs: Math.round(performance.now() - start),
      timestamp: new Date().toLocaleTimeString(),
      label: options.label,
      authMode,
      tokenUsed: activeToken || undefined,
    };
  }
}

export function buildCurlCommand(result: LabCallResult): string {
  const origin = result.url.startsWith('/api/business')
    ? 'http://localhost:8086'
    : 'http://localhost:8090';
  const parts = [`curl.exe -i -X ${result.method} "${origin}${result.url}"`];
  if (result.tokenUsed) {
    parts.push(`-H "Authorization: Bearer ${result.tokenUsed}"`);
  }
  if (result.requestBody !== undefined) {
    parts.push(`-H "Content-Type: application/json"`);
    parts.push(`-d '${JSON.stringify(result.requestBody)}'`);
  }
  return parts.join(' ');
}

export interface LabUser {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  status?: string;
}

export interface LabOrg {
  id: string;
  name: string;
  description?: string;
  email?: string;
  status?: string;
}

export interface LabMember {
  id: string;
  userId: string;
  organizationId?: string;
  jobTitle?: string;
  status?: string;
}

export interface LabPartnership {
  id: string;
  organizationId: string;
  partnerOrganizationId: string;
  status: string;
}

export interface LabProject {
  id: string;
  organizationId: string;
  name: string;
  description?: string;
  startDate?: string;
  endDate?: string;
  status?: string;
  priority?: string;
  createdBy?: string;
}

export interface LabProjectMember {
  id?: string;
  userId?: string;
  memberId?: string;
  role?: string;
  status?: string;
}

export interface LabTask {
  id: string;
  projectId: string;
  title: string;
  status?: string;
  priority?: string;
  estimatedHours?: number;
}

export interface LabDocument {
  id: string;
  name: string;
  projectId?: string;
  uploadedBy?: string;
  status?: string;
}

export interface LabDocVersion {
  id: string;
  documentId: string;
  versionNumber: number;
  sha256Hash?: string;
}

export interface LabDiscussion {
  id: string;
  titre: string;
  projectId: string;
  createdBy: string;
  closed?: boolean;
}

export interface LabMessage {
  id: string;
  discussionId?: string;
  authorId: string;
  content: string;
}

export interface LabBudget {
  id: number;
  project_id: string;
  organization_id: string;
  total_amount: string | number;
  currency?: string;
  status?: string;
}

export interface LabExpense {
  id: number;
  budget_id: number;
  category: string;
  amount: string | number;
  expense_date: string;
  user_id: string;
  status?: string;
  approver_id?: string;
}

export interface LabAlert {
  id: number;
  budget_id: number;
  type: string;
  level: string;
  message: string;
  is_read?: boolean;
}

export interface LabAuditEvent {
  id: string;
  eventType: string;
  sourceService: string;
  organizationId?: string;
  entityId?: string;
  eventData?: string;
  occurredAt?: string;
}

export interface LabNotification {
  id: string;
  userId?: string;
  title?: string;
  message?: string;
  type?: string;
  read?: boolean;
  createdAt?: string;
}
