import { readFileSync } from 'node:fs';
import vm from 'node:vm';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { categories, formatCurrentDateTime, formatItemDateTime, getCategoryLabel, getStatusLabel, normalizeSearch, parseItemDateTime } from '../utils/itemPresentation.js';
import { getAuthErrorMessage } from '../services/authErrors.js';
import { formatPhone, isValidPhone, PHONE_ERROR, phoneDigits } from '../utils/phoneNumber.js';
import { cities, cityLabel, isValidCity, searchCities } from '../utils/cities.js';

test('sugestões de cidade ignoram acentos e priorizam nomes mais próximos', () => {
  assert.equal(searchCities('sao')[0].value, 'SAO_PAULO');
  assert.equal(searchCities('São Paulo')[0].value, 'SAO_PAULO');
  assert.equal(searchCities('rio')[0].value, 'RIO_DE_JANEIRO');
  assert.equal(searchCities('sao paolo')[0].value, 'SAO_PAULO');
  assert.equal(searchCities('zzzzzz').length, 0);
  assert.equal(searchCities('').length, 27);
  assert.equal(cityLabel('SAO_PAULO'), 'São Paulo');
  assert.equal(isValidCity('São Paulo'), false);
  assert.equal(isValidCity('SAO_PAULO'), true);
});

test('opções de cidade correspondem aos valores aceitos pelo backend', () => {
  const source = readFileSync(new URL('../../src/main/java/com/academic/lostandfound/domain/model/City.java', import.meta.url), 'utf8');
  const values = source.slice(source.indexOf('{') + 1, source.lastIndexOf('}')).split(',').map((value) => value.trim());
  assert.deepEqual(cities.map(({ value }) => value).sort(), values.sort());
});

test('celular recebe máscara com DDD durante digitação e permite apagar', () => {
  for (const [input, expected] of [['', ''], ['1', '(1'], ['11', '(11'], ['119', '(11) 9'],
    ['1198765', '(11) 98765'], ['11987654321', '(11) 98765-4321'],
    ['(11) 98765-432', '(11) 98765-432'], ['1198765432199', '(11) 98765-4321']]) {
    assert.equal(formatPhone(input), expected);
  }
  assert.equal(phoneDigits('(11) 98765-4321'), '11987654321');
});

test('celular exige DDD válido e exatamente 11 dígitos', () => {
  for (const phone of ['11987654321', '(21) 91234-5678', '(55) 99999-9999']) {
    assert.ok(isValidPhone(phone), phone);
  }
  for (const phone of ['', '987654321', '1198765432', '119876543210', '00987654321',
    '20987654321', '11887654321', '+55 11 98765-4321', 'abc11987654321', '(11 98765-4321']) {
    assert.equal(isValidPhone(phone), false, phone);
  }
});

test('categorias e aliases são exibidos em português sem alterar os valores da API', () => {
  assert.equal(categories.find(({ value }) => value === 'DOCUMENTS').label, 'Documentos');
  assert.equal(getCategoryLabel('ACCESSORIES'), 'Acessórios');
  assert.equal(getCategoryLabel('DOCUMENTO'), 'Documentos');
  assert.equal(getCategoryLabel('OTHERS'), 'Outros');
  assert.equal(getCategoryLabel(null), 'Não informada');
});

test('busca encontra categorias traduzidas com e sem acento', () => {
  assert.ok(normalizeSearch(getCategoryLabel('ACCESSORIES')).includes(normalizeSearch('acessorios')));
  assert.ok(normalizeSearch(getCategoryLabel('ELECTRONICS')).includes(normalizeSearch('ELETRÔNICOS')));
});

test('status não confunde encontrado com recuperado', () => {
  assert.equal(getStatusLabel('FOUND'), 'Encontrado');
  assert.equal(getStatusLabel('RECUPERADO'), 'Recuperado');
  assert.equal(getStatusLabel('LOST'), 'Perdido');
});

test('data brasileira é convertida para ISO local sem deslocar o horário', () => {
  assert.equal(parseItemDateTime('08/11/2026 14:30'), '2026-11-08T14:30:00');
  assert.equal(formatItemDateTime('2026-11-08T14:30:00'), '08/11/2026 14:30');
  assert.equal(formatCurrentDateTime(new Date(2026, 10, 8, 0, 5)), '08/11/2026 00:05');
});

test('datas impossíveis, vazias e horários inválidos são rejeitados', () => {
  for (const value of ['', '31/04/2026 12:00', '29/02/2026 12:00', '01/00/2026 12:00',
    '01/01/0000 12:00', '01/01/2026 24:00', '01/01/2026 12:60', '2026-11-08T12:00']) {
    assert.throws(() => parseItemDateTime(value), Error, value);
  }
  assert.equal(formatItemDateTime('invalid'), 'Não informada');
  assert.equal(formatItemDateTime(null), 'Não informada');
});

test('validação respeita anos bissextos inclusive séculos', () => {
  assert.equal(parseItemDateTime('29/02/2000 23:59'), '2000-02-29T23:59:00');
  assert.equal(parseItemDateTime('29/02/2028 00:00'), '2028-02-29T00:00:00');
  assert.throws(() => parseItemDateTime('29/02/2100 12:00'));
});

test('respostas 5xx não são apresentadas como credenciais inválidas nem expõem detalhes', async () => {
  for (const status of [500, 502, 503, 504]) {
    const message = await getAuthErrorMessage(new Response('database internal details', { status }), 'login');
    assert.match(message, /indisponível/);
    assert.doesNotMatch(message, /senha inválidos|database/);
  }
});

test('resposta 429 é apresentada como excesso de tentativas', async () => {
  assert.match(await getAuthErrorMessage(new Response('', { status: 429 }), 'login'), /Muitas tentativas/);
});

test('cadastro traduz e-mail e telefone duplicados e não exibe JSON ou HTML bruto', async () => {
  assert.equal(await getAuthErrorMessage(new Response('Email already in use', { status: 400 }), 'register'), 'Este e-mail já está cadastrado.');
  assert.equal(await getAuthErrorMessage(new Response('Phone number already in use', { status: 400 }), 'register'), 'Este telefone já está cadastrado.');
  const message = await getAuthErrorMessage(new Response('<html>internal</html>', { status: 400 }), 'register');
  assert.doesNotMatch(message, /html|internal/);
});

test('403 não permite distinguir falha do banco de credenciais incorretas', async () => {
  const message = await getAuthErrorMessage(new Response('', { status: 403 }), 'login');
  assert.match(message, /tente novamente mais tarde/);
  assert.doesNotMatch(message, /senha inválidos/);
});




// Execute the service with a simulated React Native platform and fetch; no network requests.
function authClient(fetch, apiUrl) {
  const source = readFileSync(new URL('../services/authService.js', import.meta.url), 'utf8')
    .replace(/^import .*;$/gm, '').replace(/export async function/g, 'async function');
  const sandbox = {
    Platform: { OS: 'android' }, process: { env: { EXPO_PUBLIC_API_URL: apiUrl } },
    fetch, getAuthErrorMessage, isValidPhone, PHONE_ERROR, phoneDigits,
  };
  vm.createContext(sandbox);
  vm.runInContext(source, sandbox);
  return sandbox;
}

test('login e cadastro respeitam a URL configurada no aplicativo', async () => {
  const urls = [];
  const client = authClient(async (url) => {
    urls.push(url);
    return new Response(JSON.stringify({ token: 'test-token', userId: 1 }));
  }, 'https://example.invalid');
  await client.loginUser('test@example.invalid', 'password');
  await client.registerUser({ phoneString: '11987654321' });
  assert.deepEqual(urls, ['https://example.invalid/auth/login', 'https://example.invalid/auth/register']);
});

test('Android usa a mesma URL do emulador no login e cadastro', async () => {
  const urls = [];
  const client = authClient(async (url) => {
    urls.push(url);
    return new Response(JSON.stringify({ token: 'test-token', userId: 1 }));
  });
  await client.loginUser('test@example.invalid', 'password');
  await client.registerUser({ phoneString: '11987654321' });
  assert.deepEqual(urls, ['http://10.0.2.2:8080/auth/login', 'http://10.0.2.2:8080/auth/register']);
});

test('falha de rede tem mensagem clara no login e no cadastro', async () => {
  const client = authClient(async () => { throw new TypeError('Failed to fetch'); });
  await assert.rejects(client.loginUser('test@example.invalid', 'password'), /conectar ao servidor/);
  await assert.rejects(client.registerUser({ phoneString: '11987654321' }), /conectar ao servidor/);
});

test('cadastro envia apenas dígitos e rejeita celular inválido antes da requisição', async () => {
  const bodies = [];
  const client = authClient(async (_url, options) => {
    bodies.push(JSON.parse(options.body));
    return new Response('{}');
  });
  await client.registerUser({ phoneString: '(11) 98765-4321' });
  assert.equal(bodies[0].phoneString, '11987654321');
  await assert.rejects(client.registerUser({ phoneString: '987654321' }), /DDD/);
  assert.equal(bodies.length, 1);
});

test('login rejeita respostas de sucesso sem token ou identificação', async () => {
  for (const body of ['not-json', '{}', '{"token":"","userId":1}', '{"token":"test"}']) {
    const client = authClient(async () => new Response(body));
    await assert.rejects(client.loginUser('test@example.invalid', 'password'), /resposta de login inválida/);
  }
});

test('login diferencia respostas HTTP 401, 429 e 503', async () => {
  for (const [status, pattern] of [[401, /E-mail ou senha inválidos/], [429, /Muitas tentativas/], [503, /indisponível/]]) {
    const client = authClient(async () => new Response('', { status }));
    await assert.rejects(client.loginUser('test@example.invalid', 'password'), pattern);
  }
});


test('perfis mostram somente an?ncios do usu?rio e nunca atribuem itens sem autor', async () => {
  const { getProfileItems, getItemOwner, getInitials } = await import('../utils/profile.js');
  const items = [{ id: 1, userId: 7 }, { id: 2, user: { id: '7', name: 'Maria Silva' } }, { id: 3, owner: { id: 9 } }, { id: 4 }];
  assert.deepEqual(getProfileItems(items, 7).map(({ id }) => id), [1, 2]);
  assert.deepEqual(getProfileItems(items, null), []);
  assert.deepEqual(getProfileItems(items, 99), []);
  assert.equal(getItemOwner(items[1]).name, 'Maria Silva');
  assert.equal(getItemOwner(items[3]).id, null);
  assert.equal(getInitials('  Maria Silva  '), 'MS');
  assert.equal(getInitials(''), '?');
});
