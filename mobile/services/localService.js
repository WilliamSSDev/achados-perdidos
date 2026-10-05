import { Platform } from 'react-native';

const API_BASE_URL = process.env.EXPO_PUBLIC_API_URL || (
  Platform.OS === 'android'
    ? 'http://10.0.2.2:8080'
    : 'http://localhost:8080'
);

function authorizationHeaders(token) {
  return {
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json',
  };
}

export async function getLocals(token) {
  const response = await fetch(`${API_BASE_URL}/locals`, {
    headers: authorizationHeaders(token),
  });

  if (!response.ok) {
    throw new Error((await response.text()) || 'Não foi possível carregar os locais.');
  }

  return response.json();
}

export async function ensureLocal(token, name) {
  const response = await fetch(`${API_BASE_URL}/locals/ensure`, {
    method: 'POST',
    headers: authorizationHeaders(token),
    body: JSON.stringify({
      name,
      address: name,
      latitude: 0,
      longitude: 0,
    }),
  });

  if (!response.ok) {
    throw new Error((await response.text()) || 'Não foi possível criar o local.');
  }

  return response.json();
}
