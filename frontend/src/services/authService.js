import axiosClient, { getStoredSessionUser } from '../api/axiosClient.js';
import { withDataSource } from './dataMode.js';

export const authService = {
  async login(credentials) {
    return withDataSource(
      (store) => store.login(credentials.email, credentials.password),
      async () => {
        const { data } = await axiosClient.post('/auth/login', credentials);
        return data;
      }
    );
  },

  async register(payload) {
    return withDataSource(
      (store) => store.register(payload),
      async () => {
        const { data } = await axiosClient.post('/auth/register', payload);
        return data;
      }
    );
  },

  async getCurrentUser() {
    return withDataSource(
      async () => {
        const stored = getStoredSessionUser();
        if (!stored) {
          throw new Error('No active session.');
        }
        return stored;
      },
      async () => {
        const { data } = await axiosClient.get('/users/me');
        return data;
      }
    );
  },
};
