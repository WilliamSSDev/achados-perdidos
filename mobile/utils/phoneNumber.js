const mobilePattern = /^(?:1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])9[0-9]{8}$/;

export const PHONE_ERROR = 'Informe um celular com DDD no formato (11) 99999-9999.';

export function phoneDigits(value) {
  return value.replace(/[^0-9]/g, '');
}

export function isValidPhone(value) {
  const phone = value.trim();
  if (!/^(?:[0-9]{11}|\([0-9]{2}\) [0-9]{5}-[0-9]{4})$/.test(phone)) return false;
  return mobilePattern.test(phoneDigits(phone));
}

export function formatPhone(value) {
  const digits = phoneDigits(value).slice(0, 11);
  if (!digits) return '';
  if (digits.length <= 2) return `(${digits}`;
  if (digits.length <= 7) return `(${digits.slice(0, 2)}) ${digits.slice(2)}`;
  return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`;
}
