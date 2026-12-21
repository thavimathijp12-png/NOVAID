import { isMockMode } from '../config/env.js';

let mockStorePromise = null;

export async function getMockStore() {
  if (!mockStorePromise) {
    mockStorePromise = import('../mock/mockStore.js').then((m) => m.mockStore);
  }
  return mockStorePromise;
}

export async function withDataSource(mockHandler, apiHandler) {
  if (isMockMode()) {
    const store = await getMockStore();
    return mockHandler(store);
  }
  return apiHandler();
}

export function toPagedResponse(items = [], page = 0, size = 12) {
  const safeSize = Math.max(1, Number(size) || 12);
  const safePage = Math.max(0, Number(page) || 0);
  const totalElements = items.length;
  const totalPages = Math.max(1, Math.ceil(totalElements / safeSize));
  const start = safePage * safeSize;
  const content = items.slice(start, start + safeSize);
  return {
    content,
    page: safePage,
    size: safeSize,
    totalElements,
    totalPages: totalElements === 0 ? 0 : totalPages,
    first: safePage === 0,
    last: totalElements === 0 || safePage >= totalPages - 1,
  };
}
