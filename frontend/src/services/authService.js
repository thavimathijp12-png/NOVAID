import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const authService = {
  async login(credentials) {
    if (isMockMode()) {
      return mockStore.login(credentials.email, credentials.password);
    }
    const { data } = await axiosClient.post('/auth/login', credentials);
    return data;
  },

  async register(payload) {
    if (isMockMode()) {
      return mockStore.register(payload);
    }
    const { data } = await axiosClient.post('/auth/register', payload);
    return data;
  },
};
