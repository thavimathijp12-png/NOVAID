import axiosClient from '../api/axiosClient.js';
import { withDataSource } from './dataMode.js';

export const userService = {
  async updateProfile(userId, payload) {
    return withDataSource(
      (store) => store.updateProfile(userId, payload),
      async () => {
        const body = {
          fullName: payload.fullName,
          phone: payload.phone,
          city: payload.city,
        };
        if (typeof payload.emailNotifications === 'boolean') {
          body.emailNotifications = payload.emailNotifications;
        }
        if (typeof payload.recoveryAlerts === 'boolean') {
          body.recoveryAlerts = payload.recoveryAlerts;
        }
        if (typeof payload.privacyMaskContact === 'boolean') {
          body.privacyMaskContact = payload.privacyMaskContact;
        }
        const { data } = await axiosClient.put('/users/me', body);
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
