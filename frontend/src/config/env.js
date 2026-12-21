const rawApiBase =
  typeof import.meta !== 'undefined' && import.meta.env
    ? import.meta.env.VITE_API_BASE_URL
    : typeof process !== 'undefined'
      ? process.env?.VITE_API_BASE_URL
      : undefined;

const rawDataMode =
  typeof import.meta !== 'undefined' && import.meta.env
    ? import.meta.env.VITE_DATA_MODE
    : typeof process !== 'undefined'
      ? process.env?.VITE_DATA_MODE
      : undefined;

const rawAppName =
  typeof import.meta !== 'undefined' && import.meta.env
    ? import.meta.env.VITE_APP_NAME
    : typeof process !== 'undefined'
      ? process.env?.VITE_APP_NAME
      : undefined;

export const ENV = {
  API_BASE_URL: rawApiBase || 'http://localhost:8080/api',
  DATA_MODE: (rawDataMode || 'api').toLowerCase(),
  APP_NAME: rawAppName || 'NOVAID',
};

export const isMockMode = () => ENV.DATA_MODE === 'mock';
export const isApiMode = () => !isMockMode();
