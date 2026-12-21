import axios from 'axios';
import { ENV } from '../config/env.js';

const TOKEN_STORAGE_KEY = 'novaid_access_token';
const SESSION_STORAGE_KEY = 'novaid_session_user';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredAuth(token, user) {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
  }
  if (user) {
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(user));
  }
}

export function clearStoredAuth() {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
  localStorage.removeItem(SESSION_STORAGE_KEY);
}

export function getStoredSessionUser() {
  const raw = localStorage.getItem(SESSION_STORAGE_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function extractApiError(error, fallback = 'An unexpected error occurred.') {
  if (!error) return fallback;
  const data = error.response?.data;
  if (data) {
    if (data.validationErrors && typeof data.validationErrors === 'object') {
      const details = Object.values(data.validationErrors).filter(Boolean);
      if (details.length > 0) {
        return details.join(' ');
      }
    }
    if (data.message) return data.message;
    if (data.error) return data.error;
    if (Array.isArray(data.errors) && data.errors.length > 0) {
      return data.errors[0];
    }
  }
  if (error.message) return error.message;
  return fallback;
}

const axiosClient = axios.create({
  baseURL: ENV.API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

axiosClient.interceptors.request.use(
  (config) => {
    const token = getStoredToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    if (config.data instanceof FormData) {
      config.headers['Content-Type'] = 'multipart/form-data';
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      clearStoredAuth();
      if (
        typeof window !== 'undefined' &&
        typeof window.dispatchEvent === 'function' &&
        !window.location?.pathname?.startsWith('/login')
      ) {
        window.dispatchEvent(new CustomEvent('novaid:unauthorized'));
      }
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
