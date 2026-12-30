import { mockNotifications } from '../mocks/mockNotifications';
import type { AppNotification } from '../types/notification';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localNotifications: AppNotification[] = structuredClone(mockNotifications);

export const notificationService = {
  async getAll(): Promise<AppNotification[]> {
    if (USE_MOCKS) return mockDelay(localNotifications);
    const { data } = await apiClient.get<AppNotification[]>('/api/notifications');
    return data;
  },

  async markAsRead(id: string): Promise<AppNotification> {
    if (USE_MOCKS) {
      localNotifications = localNotifications.map((n) =>
        n.id === id ? { ...n, isRead: true } : n,
      );
      return mockDelay(localNotifications.find((n) => n.id === id)!);
    }
    const { data } = await apiClient.patch<AppNotification>(`/api/notifications/${id}/read`);
    return data;
  },

  async markAllAsRead(): Promise<AppNotification[]> {
    if (USE_MOCKS) {
      localNotifications = localNotifications.map((n) => ({ ...n, isRead: true }));
      return mockDelay(localNotifications);
    }
    const unread = localNotifications.filter((n) => !n.isRead);
    await Promise.all(unread.map((n) => apiClient.patch(`/api/notifications/${n.id}/read`)));
    return this.getAll();
  },

  async remove(id: string): Promise<void> {
    if (USE_MOCKS) {
      localNotifications = localNotifications.filter((n) => n.id !== id);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/notifications/${id}`);
  },
};
