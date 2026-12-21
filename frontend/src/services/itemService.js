import axiosClient from '../api/axiosClient';
import { isMockMode } from '../config/env';
import { mockStore } from '../mock/mockStore';

export const itemService = {
  async getItems(userId, filters = {}) {
    if (isMockMode()) {
      return mockStore.getItems(userId, filters);
    }
    const { data } = await axiosClient.get('/items', { params: filters });
    return data;
  },

  async getItemById(userId, itemId, isAdmin = false) {
    if (isMockMode()) {
      return mockStore.getItemById(userId, itemId, isAdmin);
    }
    const { data } = await axiosClient.get(`/items/${itemId}`);
    return data;
  },

  async createItem(userId, payload) {
    if (isMockMode()) {
      return mockStore.createItem(userId, payload);
    }
    const { data } = await axiosClient.post('/items', payload);
    return data;
  },

  async updateItem(userId, itemId, payload) {
    if (isMockMode()) {
      return mockStore.updateItem(userId, itemId, payload);
    }
    const { data } = await axiosClient.put(`/items/${itemId}`, payload);
    return data;
  },

  async deleteItem(userId, itemId) {
    if (isMockMode()) {
      return mockStore.deleteItem(userId, itemId);
    }
    const { data } = await axiosClient.delete(`/items/${itemId}`);
    return data;
  },

  async toggleLostMode(userId, itemId, payload) {
    if (isMockMode()) {
      return mockStore.toggleLostMode(userId, itemId, payload);
    }
    const { data } = await axiosClient.patch(`/items/${itemId}/lost-mode`, payload);
    return data;
  },

  async getQrDetails(userId, itemId) {
    if (isMockMode()) {
      return mockStore.getQrDetails(userId, itemId);
    }
    const { data } = await axiosClient.get(`/items/${itemId}/qr`);
    return data;
  },

  async regenerateQrToken(userId, itemId) {
    if (isMockMode()) {
      return mockStore.regenerateQrToken(userId, itemId);
    }
    const { data } = await axiosClient.post(`/items/${itemId}/qr/regenerate`);
    return data;
  },
};
