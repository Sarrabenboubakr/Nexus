export interface Organization {
  id: string; // UUID in organization-service
  name: string;
  description?: string;
  industry?: string;
  email?: string;
  phone?: string;
  address?: string;
  website?: string;
  logoUrl?: string;
  status: string; // e.g., ACTIVE, PENDING, SUSPENDED
  createdAt?: string;
  updatedAt?: string;
  memberCount?: number;
  teamCount?: number;
  activeProjects?: number;
}

export interface Team {
  id: string;
  name: string;
  description?: string;
  createdBy?: string;
  createdAt?: string;
  organizationId: string;
}

export interface OrganizationMember {
  id: string;
  organizationId: string;
  teamId?: string;
  teamName?: string;
  userId?: string;
  fullName?: string;
  email?: string;
  role: string;
  status: string;
  joinedAt?: string;
}
