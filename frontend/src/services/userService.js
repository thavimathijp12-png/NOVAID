import axiosClient from '../api/axiosClient.js';
import { withDataSource } from './dataMode.js';

export const userService = {
  async updateProfile(userId, payload) {
    return withDataSource(
      (store) => store.updateProfile(userId, payload),
      async () => {
        const { data } = await axiosClient.put('/users/me', {
          fullName: payload.fullName,
          phone: payload.phone,
          city: payload.city,
        });
        return data;
      }
    );
  },

  async changePassword(userId, currentPassword, newPassword) {
    return withDataSource(
      (store) => store.changePassword(userId, currentPassword, newPassword),
      async () => {
        const { data } = await axiosClient.put('/users/me/password', {
          currentPassword,
          newPassword,
        });
        return data;
      }
    );
  },
};
