export interface ApiError {
  status: number;
  message: string;
  isServiceUnavailable?: boolean;
}

export type SortDirection = 'asc' | 'desc';

export interface ActivityItem {
  id: string;
  timestamp: string;
  organizationName: string;
  actorName: string;
  action: string;
  target: string;
  hash?: string;
  category: 'project' | 'task' | 'collaboration' | 'budget' | 'organization' | 'document';
}
