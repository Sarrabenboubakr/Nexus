export type UserRole = 'ADMIN' | 'PROJECT_MANAGER' | 'FINANCE_LEAD' | 'MEMBER' | 'VIEWER';

export interface User {
  id: string; // UUID in user-service
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  role?: UserRole; // Frontend display metadata (user-service does not persist role yet)
  organizationId?: string;
  organizationName?: string;
  jobTitle?: string;
  status?: 'ACTIVE' | 'INVITED' | 'INACTIVE';
  createdAt?: string;
  updatedAt?: string;
}

export interface UserRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
}
