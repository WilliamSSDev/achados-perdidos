// Values must match the backend City enum (currently Brazilian states).
export const cities = [
  ['ACRE', 'Acre'], ['ALAGOAS', 'Alagoas'], ['AMAPA', 'Amapá'], ['AMAZONAS', 'Amazonas'],
  ['BAHIA', 'Bahia'], ['CEARA', 'Ceará'], ['DISTRITO_FEDERAL', 'Distrito Federal'],
  ['ESPIRITO_SANTO', 'Espírito Santo'], ['GOIAS', 'Goiás'], ['MARANHAO', 'Maranhão'],
  ['MATO_GROSSO', 'Mato Grosso'], ['MATO_GROSSO_DO_SUL', 'Mato Grosso do Sul'],
  ['MINAS_GERAIS', 'Minas Gerais'], ['PARA', 'Pará'], ['PARAIBA', 'Paraíba'], ['PARANA', 'Paraná'],
  ['PERNAMBUCO', 'Pernambuco'], ['PIAUI', 'Piauí'], ['RIO_DE_JANEIRO', 'Rio de Janeiro'],
  ['RIO_GRANDE_DO_NORTE', 'Rio Grande do Norte'], ['RIO_GRANDE_DO_SUL', 'Rio Grande do Sul'],
  ['RONDONIA', 'Rondônia'], ['RORAIMA', 'Roraima'], ['SANTA_CATARINA', 'Santa Catarina'],
  ['SAO_PAULO', 'São Paulo'], ['SERGIPE', 'Sergipe'], ['TOCANTINS', 'Tocantins'],
].map(([value, label]) => ({ value, label }));

const normalize = (value) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/_/g, ' ').trim();

export function cityLabel(value) {
  return cities.find((city) => city.value === value)?.label || value || '';
}

export function isValidCity(value) {
  return cities.some((city) => city.value === value);
}

function distance(a, b) {
  let row = Array.from({ length: b.length + 1 }, (_, i) => i);
  for (let i = 1; i <= a.length; i++) {
    const next = [i];
    for (let j = 1; j <= b.length; j++) {
      next[j] = Math.min(next[j - 1] + 1, row[j] + 1, row[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    }
    row = next;
  }
  return row[b.length];
}

export function searchCities(query) {
  const term = normalize(query);
  if (!term) return cities;
  return cities.map((city) => {
    const name = normalize(city.label);
    const score = name === term ? 0 : name.startsWith(term) ? 1 : name.includes(term) ? 2 : 3 + distance(term, name);
    return { city, score };
  }).filter(({ score }) => score <= 2 || (term.length >= 3 && score <= 5))
    .sort((a, b) => a.score - b.score || a.city.label.localeCompare(b.city.label, 'pt-BR'))
    .map(({ city }) => city);
}
