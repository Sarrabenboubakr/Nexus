export interface AppNotification {
  id: string; // MongoDB ObjectId string in notification-service
  userId: string;
  title: string;
  message: string;
  type: 'TASK_DEADLINE' | 'COLLABORATION' | 'BUDGET_ALERT' | 'PROJECT_UPDATE' | 'SYSTEM' | string;
  isRead: boolean;
  createdAt: string;
}
