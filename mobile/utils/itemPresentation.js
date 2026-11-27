export const categories = [
  { value: 'ELECTRONICS', label: 'Eletrônicos' },
  { value: 'DOCUMENTS', label: 'Documentos' },
  { value: 'ACCESSORIES', label: 'Acessórios' },
  { value: 'BAGS', label: 'Bolsas e mochilas' },
  { value: 'CLOTHES', label: 'Roupas' },
  { value: 'ANIMALS', label: 'Animais' },
  { value: 'KEYS', label: 'Chaves' },
  { value: 'OTHER', label: 'Outros' },
];

export const normalizeSearch = (value) => String(value || '')
  .normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toLowerCase();

export function getCategoryLabel(value) {
  const key = String(value || '').trim().toUpperCase();
  if (key === 'DOCUMENTO') return 'Documentos';
  if (key === 'OTHERS') return 'Outros';
  return categories.find((category) => category.value === key)?.label || value || 'Não informada';
}

export function getStatusLabel(value) {
  const labels = {
    LOST: 'Perdido', PERDIDO: 'Perdido', FOUND: 'Encontrado', ENCONTRADO: 'Encontrado',
    RECUPERADO: 'Recuperado', RETURNED: 'Recuperado', DEVOLVIDO: 'Recuperado',
  };
  return labels[String(value || '').trim().toUpperCase()] || value || 'Não informado';
}

const pad = (value) => String(value).padStart(2, '0');

export function formatCurrentDateTime(now = new Date()) {
  return `${pad(now.getDate())}/${pad(now.getMonth() + 1)}/${now.getFullYear()} ${pad(now.getHours())}:${pad(now.getMinutes())}`;
}

export function parseItemDateTime(value) {
  const match = /^(\d{2})\/(\d{2})\/(\d{4}) (\d{2}):(\d{2})$/.exec(value.trim());
  if (!match) throw new Error('Informe a data e hora no formato DD/MM/AAAA HH:mm.');
  const [, day, month, year, hour, minute] = match.map(Number);
  const leapYear = year % 4 === 0 && (year % 100 !== 0 || year % 400 === 0);
  const daysInMonth = [31, leapYear ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  if (year < 1 || month < 1 || month > 12 || day < 1 || day > daysInMonth[month - 1] || hour > 23 || minute > 59) {
    throw new Error('Informe uma data e um horário válidos.');
  }
  // The API stores LocalDateTime: preserve the entered time without a UTC conversion.
  return `${match[3]}-${match[2]}-${match[1]}T${match[4]}:${match[5]}:00`;
}

export function formatItemDateTime(value) {
  if (!value) return 'Não informada';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return 'Não informada';
  return formatCurrentDateTime(date);
}
