import { Platform } from 'react-native';
const configuredApiUrl = process.env.EXPO_PUBLIC_API_URL;
const baseUrl = configuredApiUrl === 'same-origin' && Platform.OS === 'web'
  ? ''
  : configuredApiUrl || (Platform.OS === 'android' ? 'http://10.0.2.2:8080' : 'http://localhost:8080');
let expired = () => {};
export function onSessionExpired(callback) { expired = callback; }
export async function request(path, token, options = {}) {
  let response;
  try { response = await fetch(baseUrl + path, { ...options, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}), ...options.headers } }); }
  catch { throw new Error('Não foi possível conectar ao servidor. Verifique a conexão.'); }
  if (response.status === 401) { expired(); throw new Error('Sua sessão expirou. Entre novamente.'); }
  if (!response.ok) {
    let message = 'Não foi possível concluir a operação. Tente novamente.';
    try { const body = await response.json(); if (response.status < 500 && typeof body.message === 'string') message = body.message; } catch {}
    throw new Error(message);
  }
  return response.status === 204 ? null : response.json();
}
