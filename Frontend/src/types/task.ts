export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'REVIEW' | 'DONE' | 'BLOCKED';
export type AssignmentStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type DependencyType =
  | 'FINISH_TO_START'
  | 'START_TO_START'
  | 'FINISH_TO_FINISH'
  | 'START_TO_FINISH';

export interface Task {
  id: number; // Long in task-service
  projectId: number;
  projectName?: string;
  milestoneId?: number | null;
  milestoneName?: string;
  title: string;
  description?: string;
  priority: TaskPriority;
  status: TaskStatus;
  startDate?: string;
  dueDate?: string;
  estimatedHours?: number;
  assigneeId?: string;
  assigneeName?: string;
  assigneeOrg?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface TaskAssignment {
  id: number;
  taskId: number;
  userId: string;
  assignedBy: number;
  assignedAt?: string;
  status: AssignmentStatus;
}

export interface TaskComment {
  id: number;
  taskId: number;
  userId: string;
  authorName?: string;
  content: string;
  createdAt?: string;
}

export interface TaskDependency {
  id: number;
  taskId: number;
  dependsOnTaskId: number;
  dependencyType: DependencyType;
}
