import { request } from './api';
export const getLocals = (token) => request('/locals', token);
export const ensureLocal = (token, name) => request('/locals/ensure', token, { method: 'POST', body: JSON.stringify({ name, address: name, latitude: 0, longitude: 0 }) });
