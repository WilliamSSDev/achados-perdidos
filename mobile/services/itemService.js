import { request } from './api';
export const getItems = (token) => request('/items', token);
export const getItem = (token, id) => request('/items/' + id, token);
export const createItem = (token, payload) => request('/items/create', token, { method: 'POST', body: JSON.stringify(payload) });
export const updateItem = (token, id, payload) => request('/items/' + id, token, { method: 'PUT', body: JSON.stringify(payload) });
export const recoverItem = (token, id) => request('/items/' + id + '/recover', token, { method: 'PATCH' });
export const deleteItem = (token, id) => request('/items/' + id, token, { method: 'DELETE' });
