import axiosClient from '../api/axiosClient.js';
import { withDataSource } from './dataMode.js';

export const dashboardService = {
  async getSummary(userId) {
    return withDataSource(
      (store) => store.getDashboardSummary(userId),
      async () => {
        const { data } = await axiosClient.get('/dashboard/summary');
        return data;
      }
    );
  },
};
