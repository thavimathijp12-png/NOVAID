import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const dashboardService = {
  async getSummary(userId) {
    if (isMockMode()) {
      return mockStore.getDashboardSummary(userId);
    }
    const { data } = await axiosClient.get('/dashboard/summary');
    return data;
  },
};
