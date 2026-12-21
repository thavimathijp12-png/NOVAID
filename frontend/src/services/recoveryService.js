import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const recoveryService = {
  async getPublicQrInfo(publicToken) {
    if (isMockMode()) {
      return mockStore.getPublicQrInfo(publicToken);
    }
    const { data } = await axiosClient.get(`/public/qr/${encodeURIComponent(publicToken)}`);
    return data;
  },

  async submitPublicRequest(payload) {
    if (isMockMode()) {
      return mockStore.submitPublicRecoveryRequest(payload);
    }
    const { data } = await axiosClient.post('/public/recovery-requests', payload);
    return data;
  },

  async getRecoveryRequests(userId) {
    if (isMockMode()) {
      return mockStore.getRecoveryRequests(userId);
    }
    const { data } = await axiosClient.get('/recovery-requests');
    return data;
  },

  async getRecoveryRequestById(userId, requestId, isAdmin = false) {
    if (isMockMode()) {
      return mockStore.getRecoveryRequestById(userId, requestId, isAdmin);
    }
    const { data } = await axiosClient.get(`/recovery-requests/${requestId}`);
    return data;
  },

  async updateRecoveryStatus(userId, requestId, payload, isAdmin = false) {
    if (isMockMode()) {
      return mockStore.updateRecoveryStatus(userId, requestId, payload, isAdmin);
    }
    const { data } = await axiosClient.patch(`/recovery-requests/${requestId}/status`, payload);
    return data;
  },
};
