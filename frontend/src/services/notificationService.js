import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const notificationService = {
  async getNotifications(userId) {
    if (isMockMode()) {
      return mockStore.getNotifications(userId);
    }
    const { data } = await axiosClient.get('/notifications');
    return data;
  },

  async markAsRead(userId, notificationId) {
    if (isMockMode()) {
      return mockStore.markNotificationRead(userId, notificationId);
    }
    const { data } = await axiosClient.patch(`/notifications/${notificationId}/read`);
    return data;
  },

  async markAllAsRead(userId) {
    if (isMockMode()) {
      return mockStore.markAllNotificationsRead(userId);
    }
    const { data } = await axiosClient.patch('/notifications/read-all');
    return data;
  },
};
