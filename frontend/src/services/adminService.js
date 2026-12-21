import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const adminService = {
  async getOverview() {
    if (isMockMode()) {
      return mockStore.getAdminOverview();
    }
    const { data } = await axiosClient.get('/admin/overview');
    return data;
  },

  async getUsers() {
    if (isMockMode()) {
      return mockStore.getAdminUsers();
    }
    const { data } = await axiosClient.get('/admin/users');
    return data;
  },

  async toggleUserStatus(userId) {
    if (isMockMode()) {
      return mockStore.toggleUserStatus(userId);
    }
    const { data } = await axiosClient.patch(`/admin/users/${userId}/toggle-status`);
    return data;
  },

  async getItems() {
    if (isMockMode()) {
      return mockStore.getAdminItems();
    }
    const { data } = await axiosClient.get('/admin/items');
    return data;
  },

  async getRecoveries() {
    if (isMockMode()) {
      return mockStore.getAdminRecoveries();
    }
    const { data } = await axiosClient.get('/admin/recovery-requests');
    return data;
  },

  async getActivityLogs() {
    if (isMockMode()) {
      return mockStore.getAdminActivityLogs();
    }
    const { data } = await axiosClient.get('/admin/activity-logs');
    return data;
  },
};
