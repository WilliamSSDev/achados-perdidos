export async function getAuthErrorMessage(response, action) {
  if (response.status === 429) return 'Muitas tentativas. Aguarde um pouco e tente novamente.';
  if (response.status >= 500) return 'O serviço está indisponível no momento. Tente novamente mais tarde.';
  if (action === 'login' && response.status === 401) return 'E-mail ou senha inválidos.';
  if (action === 'login' && response.status === 403) return 'Não foi possível autenticar. Verifique os dados ou tente novamente mais tarde.';

  const body = await response.text();
  const translations = {
    'Email already in use': 'Este e-mail já está cadastrado.',
    'Phone number already in use': 'Este telefone já está cadastrado.',
  };
  if (translations[body.trim()]) return translations[body.trim()];
  return action === 'login'
    ? 'Não foi possível realizar o login. Verifique os dados e tente novamente.'
    : 'Não foi possível criar a conta. Verifique os dados e tente novamente.';
}
