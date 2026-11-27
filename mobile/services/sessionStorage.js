import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
const key = 'lostfound-session';
export async function readSession() {
  try { const value = Platform.OS === 'web' ? globalThis.sessionStorage?.getItem(key) : await SecureStore.getItemAsync(key); return value ? JSON.parse(value) : null; } catch { return null; }
}
export async function saveSession(session) {
  // Store only credentials and account ID; photos stay on the server.
  const value = session ? JSON.stringify({ token: session.token, userId: session.userId }) : null;
  try {
    if (Platform.OS === 'web') { if (value) globalThis.sessionStorage?.setItem(key, value); else globalThis.sessionStorage?.removeItem(key); }
    else if (value) await SecureStore.setItemAsync(key, value); else await SecureStore.deleteItemAsync(key);
  } catch { /* The current session remains usable if device storage is unavailable. */ }
}
