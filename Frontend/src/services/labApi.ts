import axios, { AxiosError, type Method } from 'axios';

export interface LabCallResult<T = unknown> {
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
}

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json',
  },
});

export async function callLabApi<T = unknown>(options: {
  label: string;
  method: Method;
  url: string;
  data?: unknown;
  params?: Record<string, string | number | boolean | undefined>;
}): Promise<LabCallResult<T>> {
  const start = performance.now();
  const query = options.params
    ? Object.entries(options.params)
        .filter(([, v]) => v !== undefined && v !== '')
        .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
        .join('&')
    : '';
  const displayUrl = query ? `${options.url}?${query}` : options.url;

  try {
    const res = await client.request<T>({
      method: options.method,
      url: options.url,
      data: options.data,
      params: options.params,
    });
    return {
      ok: true,
      status: res.status,
      method: String(options.method).toUpperCase(),
      url: displayUrl,
      requestBody: options.data,
      data: res.data,
      durationMs: Math.round(performance.now() - start),
      timestamp: new Date().toLocaleTimeString(),
      label: options.label,
    };
  } catch (err) {
    const axErr = err as AxiosError<unknown>;
    const status = axErr.response?.status ?? 0;
    const responseData = axErr.response?.data;
    let message = axErr.message || 'Erreur réseau';
    if (typeof responseData === 'string' && responseData.trim()) {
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
    };
  }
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
