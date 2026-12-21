import assert from 'node:assert/strict';
import test, { beforeEach } from 'node:test';

// Install minimal browser-like globals before loading NOVAID frontend modules.
const storageMap = new Map();
const dispatchedEvents = [];

globalThis.localStorage = {
  getItem(key) {
    return storageMap.has(key) ? storageMap.get(key) : null;
  },
  setItem(key, value) {
    storageMap.set(key, String(value));
  },
  removeItem(key) {
    storageMap.delete(key);
  },
  clear() {
    storageMap.clear();
  },
};

globalThis.window = {
  location: {
    pathname: '/dashboard',
    origin: 'http://localhost:5173',
  },
  dispatchEvent(evt) {
    dispatchedEvents.push(evt);
  },
};

if (typeof globalThis.CustomEvent === 'undefined') {
  globalThis.CustomEvent = class CustomEvent {
    constructor(type, options = {}) {
      this.type = type;
      this.detail = options.detail;
    }
  };
}

// Force API mode explicitly unless overridden by env
process.env.VITE_DATA_MODE = process.env.VITE_DATA_MODE || 'api';
process.env.VITE_API_BASE_URL = process.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const { ENV, isMockMode, isApiMode } = await import('../src/config/env.js');
const {
  default: axiosClient,
  getStoredToken,
  getStoredSessionUser,
  setStoredAuth,
  clearStoredAuth,
  extractApiError,
} = await import('../src/api/axiosClient.js');
const { authService } = await import('../src/services/authService.js');
const { userService } = await import('../src/services/userService.js');
const { dashboardService } = await import('../src/services/dashboardService.js');
const { itemService } = await import('../src/services/itemService.js');
const { recoveryService } = await import('../src/services/recoveryService.js');
const { notificationService } = await import('../src/services/notificationService.js');
const { adminService } = await import('../src/services/adminService.js');
const { validateItemForm, validateRecoveryRequestForm } = await import('../src/utils/validators.js');

const defaultAdapter = axiosClient.defaults.adapter;

beforeEach(() => {
  localStorage.clear();
  dispatchedEvents.length = 0;
  window.location.pathname = '/dashboard';
  axiosClient.defaults.adapter = defaultAdapter;
});

test('Environment defaults to API mode and never enables mock mode unless explicitly set', () => {
  assert.equal(ENV.DATA_MODE, 'api');
  assert.equal(isMockMode(), false);
  assert.equal(isApiMode(), true);
});

test('extractApiError joins backend validationErrors map cleanly', () => {
  const err = {
    response: {
      status: 400,
      data: {
        message: 'Input validation failed.',
        validationErrors: {
          name: 'Item name must be at least 2 characters.',
          description: 'Description must be at least 10 characters.',
        },
      },
    },
  };
  assert.equal(
    extractApiError(err),
    'Item name must be at least 2 characters. Description must be at least 10 characters.'
  );
});

test('Request interceptor attaches Bearer JWT and drops Content-Type for FormData', async () => {
  setStoredAuth('jwt-token-123', { id: 1, email: 'user@novaid.io', role: 'ROLE_USER' });

  const captured = [];
  axiosClient.defaults.adapter = async (config) => {
    captured.push({
      url: config.url,
      method: config.method,
      auth: config.headers?.Authorization,
      contentType: config.headers?.['Content-Type'],
    });
    return { status: 200, data: { ok: true }, headers: {}, config };
  };

  await itemService.createItem(1, { name: 'Laptop' });
  const form = new FormData();
  form.append('file', new Blob(['png'], { type: 'image/png' }), 'test.png');
  await itemService.uploadItemImage(5, new Blob(['png'], { type: 'image/png' }));

  assert.equal(captured[0].auth, 'Bearer jwt-token-123');
  assert.equal(captured[0].contentType, 'application/json');
  assert.equal(captured[1].auth, 'Bearer jwt-token-123');
  assert.equal(captured[1].url, '/items/5/image');
  assert.equal(captured[1].contentType, 'multipart/form-data');
});

test('Response 401 interceptor clears persisted session and dispatches novaid:unauthorized', async () => {
  setStoredAuth('expired-jwt', { id: 7, email: 'user@novaid.io' });
  assert.equal(getStoredToken(), 'expired-jwt');

  axiosClient.defaults.adapter = async (config) => {
    const error = new Error('Unauthorized');
    error.config = config;
    error.response = {
      status: 401,
      data: { message: 'JWT token has expired.' },
    };
    throw error;
  };

  await assert.rejects(() => authService.getCurrentUser(), (err) => err.response?.status === 401);

  assert.equal(getStoredToken(), null);
  assert.equal(getStoredSessionUser(), null);
  assert.equal(dispatchedEvents.length, 1);
  assert.equal(dispatchedEvents[0].type, 'novaid:unauthorized');
});

test('API mode never falls back to mockStore when backend returns an error', async () => {
  setStoredAuth('valid-token', { id: 1, email: 'user@novaid.io' });

  axiosClient.defaults.adapter = async (config) => {
    const error = new Error('Service Unavailable');
    error.config = config;
    error.response = {
      status: 503,
      data: { message: 'Database unavailable' },
    };
    throw error;
  };

  await assert.rejects(() => dashboardService.getSummary(1), (err) => err.response?.status === 503);
  await assert.rejects(() => itemService.getItems(1), (err) => err.response?.status === 503);
  await assert.rejects(() => notificationService.getNotifications(1), (err) => err.response?.status === 503);
  await assert.rejects(() => adminService.getOverview(), (err) => err.response?.status === 503);
  await assert.rejects(() => recoveryService.getPublicQrInfo('nvq_8f4a9c2e71b04d3a92e1'), (err) => err.response?.status === 503);
});

test('All domain services issue requests matching Spring Boot REST contract', async () => {
  setStoredAuth('token-abc', { id: 10, role: 'ROLE_ADMIN' });
  const calls = [];

  axiosClient.defaults.adapter = async (config) => {
    calls.push({
      method: config.method.toUpperCase(),
      url: config.url,
      params: config.params || null,
      data: typeof config.data === 'string' ? JSON.parse(config.data) : config.data,
    });
    return { status: 200, data: { content: [], unreadCount: 0 }, headers: {}, config };
  };

  await authService.register({ fullName: 'Test', email: 't@novaid.io', password: 'User@1234' });
  await authService.login({ email: 't@novaid.io', password: 'User@1234' });
  await authService.getCurrentUser();
  await userService.updateProfile(10, { fullName: 'Test 2', phone: '123', city: 'NYC', role: 'ADMIN' });
  await userService.changePassword(10, 'User@1234', 'User@5678');
  await dashboardService.getSummary(10);
  await itemService.getItems(10, { search: 'mac', category: 'Laptops', status: 'LOST', page: 1, size: 9, sortBy: 'name', sortDir: 'asc' });
  await itemService.getItemById(10, 42);
  await itemService.updateItem(10, 42, { name: 'Mac2' });
  await itemService.toggleLostMode(10, 42, { lostModeActive: true, lostMessage: 'Help' });
  await itemService.getQrDetails(10, 42);
  await itemService.downloadQrImage(42, 320);
  await itemService.regenerateQrToken(10, 42);
  await itemService.deleteItem(10, 42);
  await recoveryService.getPublicQrInfo('nvq_token_1');
  await recoveryService.submitPublicRequest({ publicToken: 'nvq_token_1', finderName: 'Sam', finderEmail: 's@e.com', message: 'Found at desk.' });
  await recoveryService.getRecoveryRequests(10, { status: 'PENDING', itemId: 42, page: 0, size: 10 });
  await recoveryService.getRecoveryRequestById(10, 99);
  await recoveryService.updateRecoveryStatus(10, 99, { status: 'ACCEPTED', ownerNotes: 'On my way' });
  await notificationService.getNotifications(10, { unreadOnly: true, page: 0, size: 12 });
  await notificationService.getUnreadCount(10);
  await notificationService.markAsRead(10, 5);
  await notificationService.markAllAsRead(10);
  await adminService.getOverview();
  await adminService.getUsers({ search: 'alex', role: 'ROLE_USER', active: true, page: 0, size: 15 });
  await adminService.toggleUserStatus(12);
  await adminService.getItems({ search: 'watch', category: 'Watches', status: 'LOST', page: 0, size: 15 });
  await adminService.getRecoveries({ search: 'sam', status: 'PENDING', page: 0, size: 15 });
  await adminService.getActivityLogs({ search: 'LOST', action: 'LOST_MODE_ENABLED', page: 0, size: 20 });

  const signatures = calls.map((c) => `${c.method} ${c.url}`);
  assert.deepEqual(signatures, [
    'POST /auth/register',
    'POST /auth/login',
    'GET /users/me',
    'PUT /users/me',
    'PUT /users/me/password',
    'GET /dashboard/summary',
    'GET /items',
    'GET /items/42',
    'PUT /items/42',
    'PATCH /items/42/lost-mode',
    'GET /items/42/qr',
    'GET /items/42/qr/image',
    'POST /items/42/qr/regenerate',
    'DELETE /items/42',
    'GET /public/qr/nvq_token_1',
    'POST /public/recovery-requests',
    'GET /recovery-requests',
    'GET /recovery-requests/99',
    'PATCH /recovery-requests/99/status',
    'GET /notifications',
    'GET /notifications/unread-count',
    'PATCH /notifications/5/read',
    'PATCH /notifications/read-all',
    'GET /admin/overview',
    'GET /admin/users',
    'PATCH /admin/users/12/toggle-status',
    'GET /admin/items',
    'GET /admin/recovery-requests',
    'GET /admin/activity-logs',
  ]);

  // Verify updateProfile strips forbidden fields like role
  const profileCall = calls.find((c) => c.url === '/users/me' && c.method === 'PUT');
  assert.deepEqual(profileCall.data, { fullName: 'Test 2', phone: '123', city: 'NYC' });

  // Verify query parameters forwarded cleanly
  const itemsCall = calls.find((c) => c.url === '/items' && c.method === 'GET');
  assert.deepEqual(itemsCall.params, {
    search: 'mac',
    category: 'Laptops',
    status: 'LOST',
    page: 1,
    size: 9,
    sortBy: 'name',
    sortDir: 'asc',
  });
});

test('Frontend form validators catch invalid item and recovery inputs', () => {
  const itemErrors = validateItemForm({ name: 'A', category: '', brand: '', model: '', description: 'short' });
  assert.ok(itemErrors.name && itemErrors.category && itemErrors.brand && itemErrors.model && itemErrors.description);

  const recErrors = validateRecoveryRequestForm({ finderName: 'J', finderEmail: 'bad', message: 'tiny' });
  assert.ok(recErrors.finderName && recErrors.finderEmail && recErrors.message);
});

if (process.env.NOVAID_LIVE_E2E === 'true') {
  test('Live E2E: All frontend services communicate with live Spring Boot + MySQL 8 backend', async () => {
    const uniqueSuffix = Date.now();
    const userEmail = `phase9.live.${uniqueSuffix}@novaid.io`;

    // 1. Register + Login + Logout + Invalid Password
    const reg = await authService.register({
      fullName: 'Phase Nine Verifier',
      email: userEmail,
      phone: '+1 415 555 0133',
      city: 'Seattle',
      password: 'User@1234',
    });
    assert.ok(reg.token);
    assert.equal(reg.user.role, 'ROLE_USER');
    setStoredAuth(reg.token, reg.user);

    const me = await authService.getCurrentUser();
    assert.equal(me.email, userEmail);

    const updatedMe = await userService.updateProfile(me.id, {
      fullName: 'Phase Nine Updated',
      phone: '+1 206 555 0144',
      city: 'Bellevue',
    });
    assert.equal(updatedMe.city, 'Bellevue');

    // Logout & Re-login
    clearStoredAuth();
    assert.equal(getStoredToken(), null);

    await assert.rejects(
      () => authService.login({ email: userEmail, password: 'WrongPassword1!' }),
      (err) => err.response?.status === 401
    );

    const loginData = await authService.login({ email: userEmail, password: 'User@1234' });
    setStoredAuth(loginData.token, loginData.user);

    // 2. Role restriction: standard user blocked from admin APIs -> 403
    await assert.rejects(
      () => adminService.getOverview(),
      (err) => err.response?.status === 403
    );

    // 3. Item CRUD + PNG Upload + QR + Token Rotation
    const created = await itemService.createItem(loginData.user.id, {
      name: 'Phase 9 Hardware Key',
      category: 'Other Personal Belongings',
      brand: 'Yubico',
      model: 'YubiKey 5C NFC',
      description: 'USB-C hardware security key on silver keyring.',
      showPublicDescription: true,
    });
    assert.ok(created.id);
    assert.ok(created.publicToken.startsWith('nvq_'));

    const pngHeader = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d]);
    const pngFile = new File([pngHeader], 'test-key.png', { type: 'image/png' });
    // Force fetch adapter in Node 24 when sending Web FormData so multipart boundary is generated accurately like a browser
    const previousAdapter = axiosClient.defaults.adapter;
    axiosClient.defaults.adapter = 'fetch';
    const uploaded = await itemService.uploadItemImage(created.id, pngFile);
    axiosClient.defaults.adapter = previousAdapter;
    assert.ok(uploaded.imageUrl.startsWith(`/api/items/${created.id}/image?file=`));

    const updatedItem = await itemService.updateItem(loginData.user.id, created.id, {
      name: 'Phase 9 Hardware Key Pro',
      category: 'Other Personal Belongings',
      brand: 'Yubico',
      model: 'YubiKey 5C NFC',
      description: 'Updated USB-C hardware security key description.',
      showPublicDescription: true,
    });
    assert.equal(updatedItem.name, 'Phase 9 Hardware Key Pro');

    const pagedItems = await itemService.getItems(loginData.user.id, { search: 'YubiKey', page: 0, size: 10 });
    assert.equal(pagedItems.totalElements, 1);

    const qrDetails = await itemService.getQrDetails(loginData.user.id, created.id);
    assert.ok(qrDetails.qrImageUrl.startsWith('data:image/png;base64,'));

    const qrPngBlob = await itemService.downloadQrImage(created.id, 280);
    const pngByteLen = qrPngBlob.size ?? qrPngBlob.byteLength ?? qrPngBlob.length ?? 0;
    assert.ok(pngByteLen > 100);

    const rotated = await itemService.regenerateQrToken(loginData.user.id, created.id);
    assert.notEqual(rotated.publicToken, created.publicToken);

    await assert.rejects(
      () => recoveryService.getPublicQrInfo(created.publicToken),
      (err) => err.response?.status === 404
    );

    // 4. Lost Mode Toggle & Public Lookup
    const lostOn = await itemService.toggleLostMode(loginData.user.id, created.id, {
      lostModeActive: true,
      lostMessage: 'Dropped near Pike Place concierge.',
    });
    assert.equal(lostOn.lostModeActive, true);
    assert.equal(lostOn.status, 'LOST');

    const publicInfo = await recoveryService.getPublicQrInfo(rotated.publicToken);
    assert.equal(publicInfo.itemName, 'Phase 9 Hardware Key Pro');
    assert.equal(publicInfo.lostModeActive, true);
    assert.equal(publicInfo.ownerAlias, 'Verified NOVAID Owner');
    assert.equal(JSON.stringify(publicInfo).includes(userEmail), false);

    const lostOff = await itemService.toggleLostMode(loginData.user.id, created.id, {
      lostModeActive: false,
      lostMessage: '',
    });
    assert.equal(lostOff.lostModeActive, false);
    assert.equal(lostOff.status, 'ACTIVE');

    // Reactivate Lost Mode and complete recovery submission -> accept -> recovered
    await itemService.toggleLostMode(loginData.user.id, created.id, {
      lostModeActive: true,
      lostMessage: 'Lost at concourse A.',
    });

    const submission = await recoveryService.submitPublicRequest({
      publicToken: rotated.publicToken,
      finderName: 'Alex Finder',
      finderEmail: `finder.${uniqueSuffix}@example.com`,
      foundLocation: 'Concourse A Desk',
      message: 'Left your hardware key at the main info desk.',
    });
    assert.equal(submission.status, 'PENDING');

    const listReqs = await recoveryService.getRecoveryRequests(loginData.user.id, { status: 'PENDING', page: 0, size: 10 });
    assert.equal(listReqs.totalElements, 1);

    const reqDetail = await recoveryService.getRecoveryRequestById(loginData.user.id, submission.requestId);
    assert.equal(reqDetail.finderName, 'Alex Finder');

    const accepted = await recoveryService.updateRecoveryStatus(loginData.user.id, submission.requestId, {
      status: 'ACCEPTED',
      ownerNotes: 'Claiming today.',
    });
    assert.equal(accepted.status, 'ACCEPTED');

    const recovered = await recoveryService.updateRecoveryStatus(loginData.user.id, submission.requestId, {
      status: 'RECOVERED',
      ownerNotes: 'Recovered successfully.',
    });
    assert.equal(recovered.status, 'RECOVERED');
    assert.equal(recovered.itemStatus, 'RECOVERED');

    // 5. Notifications & Dashboard Summary
    const unreadBefore = await notificationService.getUnreadCount(loginData.user.id);
    assert.ok(unreadBefore.unreadCount >= 4);

    const notifPage = await notificationService.getNotifications(loginData.user.id, { unreadOnly: true, page: 0, size: 10 });
    assert.ok(notifPage.content.length > 0);
    await notificationService.markAsRead(loginData.user.id, notifPage.content[0].id);
    await notificationService.markAllAsRead(loginData.user.id);

    const unreadAfter = await notificationService.getUnreadCount(loginData.user.id);
    assert.equal(unreadAfter.unreadCount, 0);

    const summary = await dashboardService.getSummary(loginData.user.id);
    assert.equal(summary.totalItems, 1);
    assert.equal(summary.recoveredItems, 1);
    assert.equal(summary.unreadNotifications, 0);

    // 6. Delete created item + confirm 404 on item and public QR
    await itemService.deleteItem(loginData.user.id, created.id);
    await assert.rejects(() => itemService.getItemById(loginData.user.id, created.id), (e) => e.response?.status === 404);
    await assert.rejects(() => recoveryService.getPublicQrInfo(rotated.publicToken), (e) => e.response?.status === 404);

    // 7. Invalid token handling on live backend clears storage & dispatches novaid:unauthorized
    setStoredAuth('tampered.invalid.jwt', loginData.user);
    await assert.rejects(() => authService.getCurrentUser(), (e) => e.response?.status === 401);
    assert.equal(getStoredToken(), null);
    assert.ok(dispatchedEvents.some((evt) => evt.type === 'novaid:unauthorized'));

    // 8. Admin verification if live admin credentials are provided in test env
    if (process.env.NOVAID_LIVE_ADMIN_EMAIL && process.env.NOVAID_LIVE_ADMIN_PASSWORD) {
      const adminAuth = await authService.login({
        email: process.env.NOVAID_LIVE_ADMIN_EMAIL,
        password: process.env.NOVAID_LIVE_ADMIN_PASSWORD,
      });
      setStoredAuth(adminAuth.token, adminAuth.user);

      const overview = await adminService.getOverview();
      assert.ok(overview.totalUsers >= 2);
      const usersPage = await adminService.getUsers({ search: userEmail, page: 0, size: 10 });
      assert.equal(usersPage.totalElements, 1);
      await adminService.getItems({ page: 0, size: 10 });
      await adminService.getRecoveries({ page: 0, size: 10 });
      const logsPage = await adminService.getActivityLogs({ search: userEmail, page: 0, size: 20 });
      assert.ok(logsPage.totalElements >= 1);
    }
  });
}
