import type { BudgetStatus, ExpenseStatus, AlertLevel } from '../types/budget';
import type { PartnershipStatus } from '../types/collaboration';
import type { ProjectPriority, ProjectStatus } from '../types/project';
import type { TaskPriority, TaskStatus } from '../types/task';
import type { UserRole } from '../types/user';

export const TASK_STATUS_META: Record<TaskStatus, { label: string; badge: string; dot: string }> = {
  TODO: { label: 'To Do', badge: 'bg-slate-100 text-slate-700 border-slate-200', dot: 'bg-slate-400' },
  IN_PROGRESS: { label: 'In Progress', badge: 'bg-indigo-50 text-accent border-indigo-200', dot: 'bg-accent' },
  REVIEW: { label: 'In Review', badge: 'bg-amber-50 text-amber-700 border-amber-200', dot: 'bg-amber-500' },
  DONE: { label: 'Done', badge: 'bg-emerald-50 text-seal border-emerald-200', dot: 'bg-seal' },
  BLOCKED: { label: 'Blocked', badge: 'bg-red-50 text-red-700 border-red-200', dot: 'bg-red-500' },
};

export const TASK_PRIORITY_META: Record<TaskPriority, { label: string; badge: string }> = {
  LOW: { label: 'Low', badge: 'bg-slate-100 text-slate-600' },
  MEDIUM: { label: 'Medium', badge: 'bg-blue-50 text-blue-700' },
  HIGH: { label: 'High', badge: 'bg-amber-50 text-amber-700' },
  URGENT: { label: 'Urgent', badge: 'bg-red-50 text-red-700' },
};

export const PROJECT_STATUS_META: Record<ProjectStatus, { label: string; badge: string }> = {
  PLANNING: { label: 'Planning', badge: 'bg-slate-100 text-slate-700 border-slate-200' },
  ACTIVE: { label: 'Active', badge: 'bg-emerald-50 text-seal border-emerald-200' },
  ON_HOLD: { label: 'On Hold', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  COMPLETED: { label: 'Completed', badge: 'bg-indigo-50 text-accent border-indigo-200' },
  CANCELLED: { label: 'Cancelled', badge: 'bg-red-50 text-red-700 border-red-200' },
  ARCHIVED: { label: 'Archived', badge: 'bg-slate-100 text-slate-500 border-slate-200' },
};

export const PROJECT_PRIORITY_META: Record<ProjectPriority, { label: string; badge: string }> = {
  LOW: { label: 'Low', badge: 'bg-slate-100 text-slate-600' },
  MEDIUM: { label: 'Medium', badge: 'bg-blue-50 text-blue-700' },
  HIGH: { label: 'High', badge: 'bg-amber-50 text-amber-700' },
  CRITICAL: { label: 'Critical', badge: 'bg-red-50 text-red-700' },
};

export const PARTNERSHIP_STATUS_META: Record<PartnershipStatus, { label: string; badge: string }> = {
  PENDING: { label: 'Pending', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  ACCEPTED: { label: 'Accepted', badge: 'bg-emerald-50 text-seal border-emerald-200' },
  ACTIVE: { label: 'Active', badge: 'bg-emerald-50 text-seal border-emerald-200' },
  REJECTED: { label: 'Rejected', badge: 'bg-red-50 text-red-700 border-red-200' },
  REVOKED: { label: 'Revoked', badge: 'bg-slate-100 text-slate-600 border-slate-200' },
};

export const BUDGET_STATUS_META: Record<BudgetStatus, { label: string; badge: string }> = {
  ACTIVE: { label: 'Active', badge: 'bg-emerald-50 text-seal border-emerald-200' },
  CLOSED: { label: 'Closed', badge: 'bg-slate-100 text-slate-600 border-slate-200' },
  EXCEEDED: { label: 'Exceeded', badge: 'bg-red-50 text-red-700 border-red-200' },
};

export const EXPENSE_STATUS_META: Record<ExpenseStatus, { label: string; badge: string }> = {
  PENDING: { label: 'Pending', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  SUBMITTED: { label: 'Submitted', badge: 'bg-indigo-50 text-accent border-indigo-200' },
  APPROVED: { label: 'Approved', badge: 'bg-emerald-50 text-seal border-emerald-200' },
  REJECTED: { label: 'Rejected', badge: 'bg-red-50 text-red-700 border-red-200' },
};

export const ALERT_LEVEL_META: Record<AlertLevel, { label: string; badge: string }> = {
  INFO: { label: 'Info', badge: 'bg-indigo-50 text-accent border-indigo-200' },
  WARNING: { label: 'Warning', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  CRITICAL: { label: 'Critical', badge: 'bg-red-50 text-red-700 border-red-200' },
};

export const USER_ROLE_LABELS: Record<UserRole, string> = {
  ADMIN: 'Admin',
  PROJECT_MANAGER: 'Project Manager',
  FINANCE_LEAD: 'Finance Lead',
  MEMBER: 'Member',
  VIEWER: 'Viewer',
};
