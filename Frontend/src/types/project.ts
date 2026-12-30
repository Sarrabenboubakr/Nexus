export type ProjectStatus = 'PLANNING' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'CANCELLED' | 'ARCHIVED';
export type ProjectPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface Project {
  id: number; // Integer in project-service
  organizationId: number;
  organizationName?: string;
  name: string;
  description?: string;
  startDate?: string;
  endDate?: string;
  status: ProjectStatus;
  priority: ProjectPriority;
  createdBy?: number;
  createdAt?: string;
  updatedAt?: string;
  progress?: number; // Computed UI metric from tasks/milestones
  participatingOrgs?: string[];
  budgetAllocated?: number;
  budgetConsumed?: number;
}

export interface Milestone {
  id: number;
  projectId?: number;
  name: string;
  description?: string;
  dueDate?: string;
  status: string; // e.g., PENDING, IN_PROGRESS, COMPLETED
  createdBy?: number;
  createdAt?: string;
}

export interface ProjectParticipant {
  id: number;
  projectId?: number;
  organizationId: number;
  organizationName?: string;
  partnershipId?: number;
  status: string; // e.g., INVITED, ACCEPTED, ACTIVE
  invitedAt?: string;
  joinedAt?: string | null;
}

export interface ProjectMember {
  id: number;
  projectId?: number;
  userId: number;
  memberId?: number;
  name?: string;
  role: string;
  status: string;
  joinedAt?: string;
}
