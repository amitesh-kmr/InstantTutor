import axios from 'axios';

const viteEnvironment = (import.meta as unknown as {
  env?: { VITE_API_BASE_URL?: string };
}).env;

export const api = axios.create({
  baseURL: viteEnvironment?.VITE_API_BASE_URL || '/api'
});

api.interceptors.request.use(config => {
  const token = localStorage.getItem('instantTutorToken');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
