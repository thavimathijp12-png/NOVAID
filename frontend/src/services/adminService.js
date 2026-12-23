import axiosClient from '../api/axiosClient.js';
import { toPagedResponse, withDataSource } from './dataMode.js';

export const adminService = {
  async getOverview() {
    return withDataSource(
      (store) => store.getAdminOverview(),
      async () => {
        const { data } = await axiosClient.get('/admin/overview');
        return data;
      }
    );
  },

  async getUsers(filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getAdminUsers();
        if (filters.search?.trim()) {
          const q = filters.search.trim().toLowerCase();
          list = list.filter(
            (u) =>
              u.fullName.toLowerCase().includes(q) ||
              u.email.toLowerCase().includes(q) ||
              u.role.toLowerCase().includes(q)
          );
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 15);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 15,
          sortBy: filters.sortBy || 'createdAt',
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.search?.trim()) params.search = filters.search.trim();
        if (filters.role && filters.role !== 'ALL') params.role = filters.role;
        if (filters.active !== undefined && filters.active !== null) params.active = filters.active;
        const { data } = await axiosClient.get('/admin/users', { params });
        return data;
      }
    );
  },

  async toggleUserStatus(userId) {
    return withDataSource(
      (store) => store.toggleUserStatus(userId),
      async () => {
        const { data } = await axiosClient.patch(`/admin/users/${userId}/toggle-status`);
        return data;
      }
    );
  },

  async getItems(filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getAdminItems();
        if (filters.search?.trim()) {
          const q = filters.search.trim().toLowerCase();
          list = list.filter(
            (item) =>
              item.name.toLowerCase().includes(q) ||
              item.uniqueItemCode.toLowerCase().includes(q) ||
              item.ownerEmail.toLowerCase().includes(q)
          );
        }
        if (filters.status && filters.status !== 'ALL') {
          list = list.filter((item) => item.status === filters.status);
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 15);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 15,
          sortBy: filters.sortBy || 'createdAt',
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.search?.trim()) params.search = filters.search.trim();
        if (filters.category && filters.category !== 'ALL') params.category = filters.category;
        if (filters.status && filters.status !== 'ALL') params.status = filters.status;
        const { data } = await axiosClient.get('/admin/items', { params });
        return data;
      }
    );
  },

  async getRecoveries(filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getAdminRecoveries();
        if (filters.status && filters.status !== 'ALL') {
          list = list.filter((r) => r.status === filters.status);
        }
        if (filters.search?.trim()) {
          const q = filters.search.trim().toLowerCase();
          list = list.filter(
            (r) =>
              r.itemName.toLowerCase().includes(q) ||
              r.uniqueItemCode.toLowerCase().includes(q) ||
              r.finderName.toLowerCase().includes(q)
          );
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 15);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 15,
          sortBy: filters.sortBy || 'createdAt',
          sortDir: filters.sortDir || 'desc',
        };
        if (filters.status && filters.status !== 'ALL') params.status = filters.status;
        if (filters.search?.trim()) params.search = filters.search.trim();
        const { data } = await axiosClient.get('/admin/recovery-requests', { params });
        return data;
      }
    );
  },

  async getActivityLogs(filters = {}) {
    return withDataSource(
      async (store) => {
        let list = await store.getAdminActivityLogs();
        if (filters.search?.trim()) {
          const q = filters.search.trim().toLowerCase();
          list = list.filter(
            (log) =>
              log.action.toLowerCase().includes(q) ||
              log.actorEmail.toLowerCase().includes(q) ||
              log.target.toLowerCase().includes(q) ||
              log.detail.toLowerCase().includes(q)
          );
        }
        return toPagedResponse(list, filters.page ?? 0, filters.size ?? 20);
      },
      async () => {
        const params = {
          page: filters.page ?? 0,
          size: filters.size ?? 20,
        };
        if (filters.action && filters.action !== 'ALL') params.action = filters.action;
        if (filters.search?.trim()) params.search = filters.search.trim();
        const { data } = await axiosClient.get('/admin/activity-logs', { params });
        return data;
      }
    );
  },

  async exportActivityLogsCsv(filters = {}) {
    return withDataSource(
      async (store) => {
        const list = await store.getAdminActivityLogs();
        const escapeCell = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`;
        const lines = [
          'id,timestamp,action,actorEmail,actorUserId,target,detail',
          ...list.map((entry) =>
            [
              entry.id,
              entry.timestamp,
              entry.action,
              entry.actorEmail,
              entry.actorUserId ?? '',
              entry.target,
              entry.detail,
            ]
              .map(escapeCell)
              .join(',')
          ),
        ];
        return new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8' });
      },
      async () => {
        const params = {};
        if (filters.action && filters.action !== 'ALL') params.action = filters.action;
        if (filters.search?.trim()) params.search = filters.search.trim();
        const { data } = await axiosClient.get('/admin/activity-logs/export', {
          params,
          responseType: 'blob',
        });
        return data;
      }
    );
  },
};
