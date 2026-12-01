import { Platform } from 'react-native';
import { getAuthErrorMessage } from './authErrors';
import { isValidPhone, PHONE_ERROR, phoneDigits } from '../utils/phoneNumber';

const defaultBaseUrl = Platform.OS === 'android'
  ? 'http://10.0.2.2:8080'
  : 'http://localhost:8080';

const API_BASE_URL = process.env.EXPO_PUBLIC_API_URL || defaultBaseUrl;

export async function registerUser(payload) {
  if (!isValidPhone(payload.phoneString || '')) throw new Error(PHONE_ERROR);
  let response;

  try {
    response = await fetch(`${API_BASE_URL}/auth/register`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ ...payload, phoneString: phoneDigits(payload.phoneString) }),
    });
  } catch {
    throw new Error('Não foi possível conectar ao servidor.');
  }

  if (!response.ok) {
    throw new Error(await getAuthErrorMessage(response, 'register'));
  }
}

// LOGIN
export async function loginUser(email, password) {
  let response;
  try {
    response = await fetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      email,
      password,
    }),
    });
  } catch {
    throw new Error('Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.');
  }

  if (!response.ok) {
    throw new Error(await getAuthErrorMessage(response, 'login'));
  }

  let data;

  try {
    data = await response.json();
  } catch {
    data = null;
  }

  if (!data || typeof data.token !== 'string' || !data.token.trim() || !data.userId) {
    throw new Error('O servidor retornou uma resposta de login inválida. Tente novamente.');
  }

  return data;
}
