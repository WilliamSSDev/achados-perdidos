import { request } from './api';
export const getInbox = (token) => request('/messages/inbox', token);
export const getMessages = (token, itemId, peerId) => request('/messages?itemId=' + itemId + '&peerId=' + peerId, token);
export const sendMessage = (token, payload) => request('/messages', token, { method: 'POST', body: JSON.stringify(payload) });
