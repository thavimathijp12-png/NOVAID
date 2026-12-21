import axiosClient from '../api/axiosClient.js';
import { toPagedResponse, withDataSource } from './dataMode.js';

export const recoveryService = {
  async getPublicQrInfo(publicToken) {
    return withDataSource(
      (store) => store.getPublicQrInfo(publicToken),
      async () => {
        const { data } = await axiosClient.get(`/public/qr/${encodeURIComponent(publicToken)}`);
        return data;
      }
    );
  },

  async submitPublicRequest(payload) {
    return withDataSource(
      (store) => store.submitPublicRecoveryRequest(payload),
      async () => {
        const { data } = await axiosClient.post('/public/recovery-requests', payload);
        return data;
      }
    );
  },

  async getRecoveryRequests(userId, filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getRecoveryRequests(userId);
        if (filters.status && filters.status !== 'ALL') {
          list = list.filter((r) => r.status === filters.status);
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 12);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 12,
          sortBy: filters.sortBy || 'createdAt',
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.status && filters.status !== 'ALL') params.status = filters.status;
        if (filters.itemId) params.itemId = filters.itemId;
        const { data } = await axiosClient.get('/recovery-requests', { params });
        return data;
      }
    );
  },

  async getRecoveryRequestById(userId, requestId, isAdmin = false) {
    return withDataSource(
      (store) => store.getRecoveryRequestById(userId, requestId, isAdmin),
      async () => {
        const { data } = await axiosClient.get(`/recovery-requests/${requestId}`);
        return data;
      }
    );
  },

  async updateRecoveryStatus(userId, requestId, payload, isAdmin = false) {
    return withDataSource(
      (store) => store.updateRecoveryStatus(userId, requestId, payload, isAdmin),
      async () => {
        const { data } = await axiosClient.patch(`/recovery-requests/${requestId}/status`, payload);
        return data;
      }
    );
  },
};
