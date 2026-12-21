import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const userService = {
  async updateProfile(userId, payload) {
    if (isMockMode()) {
      return mockStore.updateProfile(userId, payload);
    }
    const { data } = await axiosClient.put('/users/me', payload);
    return data;
  },

  async changePassword(userId, currentPassword, newPassword) {
    if (isMockMode()) {
      return mockStore.changePassword(userId, currentPassword, newPassword);
    }
    const { data } = await axiosClient.put('/users/me/password', {
      currentPassword,
      newPassword,
    });
    return data;
  },
};
