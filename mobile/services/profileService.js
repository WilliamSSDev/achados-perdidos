import { request } from './api';
export const getAccount = (token) => request('/users/me', token);
export const getProfile = (token, id) => request('/users/' + id, token);
export const updateProfile = (token, profile) => request('/users/me', token, { method: 'PUT', body: JSON.stringify(profile) });
