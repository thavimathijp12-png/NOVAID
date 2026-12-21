export const ENV = {
  API_BASE_URL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  DATA_MODE: (import.meta.env.VITE_DATA_MODE || 'mock').toLowerCase(),
  APP_NAME: import.meta.env.VITE_APP_NAME || 'NOVAID',
};

export const isMockMode = () => ENV.DATA_MODE === 'mock';
