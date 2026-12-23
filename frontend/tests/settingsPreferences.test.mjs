import assert from 'node:assert/strict';
import test, { beforeEach } from 'node:test';

const storageMap = new Map();
globalThis.localStorage = {
  getItem: (key) => (storageMap.has(key) ? storageMap.get(key) : null),
  setItem: (key, val) => storageMap.set(key, String(val)),
  removeItem: (key) => storageMap.delete(key),
  clear: () => storageMap.clear(),
};
globalThis.window = {
  location: { pathname: '/settings', origin: 'http://localhost:5173' },
  dispatchEvent: () => {},
};
process.env.VITE_DATA_MODE = 'api';
process.env.VITE_API_BASE_URL = 'http://localhost:8080/api';

const { default: axiosClient, setStoredAuth } = await import('../src/api/axiosClient.js');
const { userService } = await import('../src/services/userService.js');

const defaultAdapter = axiosClient.defaults.adapter;

beforeEach(() => {
  localStorage.clear();
  axiosClient.defaults.adapter = defaultAdapter;
});

test('userService.updateProfile persists explicit privacy and notification preference booleans', async () => {
  setStoredAuth('jwt-prefs', { id: 9, email: 'alex@novaid.io', role: 'ROLE_USER' });

  let captured = null;
  axiosClient.defaults.adapter = async (config) => {
    captured = {
      url: config.url,
      method: config.method,
      data: typeof config.data === 'string' ? JSON.parse(config.data) : config.data,
    };
    return {
      status: 200,
      data: {
        id: 9,
        ...captured.data,
      },
      headers: {},
      config,
    };
  };

  const result = await userService.updateProfile(9, {
    fullName: 'Alex Mercer',
    phone: '+1 415 555 0194',
    city: 'San Francisco',
    emailNotifications: false,
    recoveryAlerts: true,
    privacyMaskContact: false,
  });

  assert.equal(captured.url, '/users/me');
  assert.equal(captured.method, 'put');
  assert.equal(captured.data.emailNotifications, false);
  assert.equal(captured.data.recoveryAlerts, true);
  assert.equal(captured.data.privacyMaskContact, false);
  assert.equal(result.emailNotifications, false);
  assert.equal(result.privacyMaskContact, false);
});

test('userService.updateProfile omits undefined preference keys so profile saves do not overwrite settings', async () => {
  setStoredAuth('jwt-prefs', { id: 9, email: 'alex@novaid.io', role: 'ROLE_USER' });

  let capturedBody = null;
  axiosClient.defaults.adapter = async (config) => {
    capturedBody = JSON.parse(config.data);
    return { status: 200, data: { id: 9, ...capturedBody }, headers: {}, config };
  };

  await userService.updateProfile(9, {
    fullName: 'Alex Mercer',
    phone: '',
    city: 'Seattle',
  });

  assert.equal(Object.hasOwn(capturedBody, 'emailNotifications'), false);
  assert.equal(Object.hasOwn(capturedBody, 'recoveryAlerts'), false);
  assert.equal(Object.hasOwn(capturedBody, 'privacyMaskContact'), false);
});
