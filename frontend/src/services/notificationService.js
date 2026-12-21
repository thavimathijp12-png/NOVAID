import axiosClient from '../api/axiosClient.js';
import { toPagedResponse, withDataSource } from './dataMode.js';

export const notificationService = {
  async getNotifications(userId, filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getNotifications(userId);
        if (filters.unreadOnly) {
          list = list.filter((n) => !n.read);
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 15);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 15,
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.unreadOnly) params.unreadOnly = true;
        const { data } = await axiosClient.get('/notifications', { params });
        return data;
      }
    );
  },

  async getUnreadCount(userId) {
    return withDataSource(
      async (store) => {
        const list = await store.getNotifications(userId);
        return { unreadCount: list.filter((n) => !n.read).length };
      },
      async () => {
        const { data } = await axiosClient.get('/notifications/unread-count');
        return data;
      }
    );
  },

  async markAsRead(userId, notificationId) {
    return withDataSource(
      (store) => store.markNotificationRead(userId, notificationId),
      async () => {
        const { data } = await axiosClient.patch(`/notifications/${notificationId}/read`);
        return data;
      }
    );
  },

  async markAllAsRead(userId) {
    return withDataSource(
      (store) => store.markAllNotificationsRead(userId),
      async () => {
        const { data } = await axiosClient.patch('/notifications/read-all');
        return data;
      }
    );
  },
};
