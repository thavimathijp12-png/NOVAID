import axiosClient from '../api/axiosClient.js';
import { toPagedResponse, withDataSource } from './dataMode.js';

export const itemService = {
  async getItems(userId, filters = {}) {
    return withDataSource(
      async (store) => {
        const list = await store.getItems(userId, filters);
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 12);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 12,
          sortBy: filters.sortBy || 'updatedAt',
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.search?.trim()) params.search = filters.search.trim();
        if (filters.category && filters.category !== 'ALL') params.category = filters.category;
        if (filters.status && filters.status !== 'ALL') params.status = filters.status;
        const { data } = await axiosClient.get('/items', { params });
        return data;
      }
    );
  },

  async getItemById(userId, itemId, isAdmin = false) {
    return withDataSource(
      (store) => store.getItemById(userId, itemId, isAdmin),
      async () => {
        const { data } = await axiosClient.get(`/items/${itemId}`);
        return data;
      }
    );
  },

  async createItem(userId, payload) {
    return withDataSource(
      (store) => store.createItem(userId, payload),
      async () => {
        const { data } = await axiosClient.post('/items', payload);
        return data;
      }
    );
  },

  async updateItem(userId, itemId, payload) {
    return withDataSource(
      (store) => store.updateItem(userId, itemId, payload),
      async () => {
        const { data } = await axiosClient.put(`/items/${itemId}`, payload);
        return data;
      }
    );
  },

  async uploadItemImage(itemId, file) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await axiosClient.post(`/items/${itemId}/image`, formData);
    return data;
  },

  async deleteItem(userId, itemId) {
    return withDataSource(
      (store) => store.deleteItem(userId, itemId),
      async () => {
        const { data } = await axiosClient.delete(`/items/${itemId}`);
        return data;
      }
    );
  },

  async toggleLostMode(userId, itemId, payload) {
    return withDataSource(
      (store) => store.toggleLostMode(userId, itemId, payload),
      async () => {
        const { data } = await axiosClient.patch(`/items/${itemId}/lost-mode`, payload);
        return data;
      }
    );
  },

  async getQrDetails(userId, itemId) {
    return withDataSource(
      (store) => store.getQrDetails(userId, itemId),
      async () => {
        const { data } = await axiosClient.get(`/items/${itemId}/qr`);
        return data;
      }
    );
  },

  async downloadQrImage(itemId, size = 300) {
    const response = await axiosClient.get(`/items/${itemId}/qr/image`, {
      params: { size, download: true },
      responseType: 'blob',
    });
    return response.data;
  },

  async regenerateQrToken(userId, itemId) {
    return withDataSource(
      (store) => store.regenerateQrToken(userId, itemId),
      async () => {
        const { data } = await axiosClient.post(`/items/${itemId}/qr/regenerate`);
        return data;
      }
    );
  },
};
