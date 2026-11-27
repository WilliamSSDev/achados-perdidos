# Auditoria de autenticação e correções do front-end

Data: 08/11/2026.

## Método e limites

O código de produção do backend não foi alterado. Os testes usaram controllers, cadeia de segurança, serviço de autorização, BCrypt e JWT reais, com UserRepository simulado por Mockito. Não houve acesso ao banco real, criação de contas reais ou interrupção de serviços.

Os 15 testes Java são de **caracterização**: passam quando reproduzem os comportamentos descritos, inclusive as falhas. Isso não significa que a autenticação esteja aprovada.

O teste contextLoads não foi executado, pois pode carregar configurações locais e conectar ao banco. Os quatro testes existentes de DateTimeParserTest passaram.

## Achados no backend — sem correção nesta entrega

| Prioridade | Problema | Evidência e consequência |
| --- | --- | --- |
| Crítica | Cadastro público aceita ADMIN | POST /auth/register retornou 200 e entregou um usuário ADMIN ao save simulado. AuthController.register copia diretamente o perfil do DTO. Não foi gravada conta real. |
| Alta | Falha do banco no login vira 403 | Simular DataAccessResourceFailureException em findByLogin produziu 403, assim como senha incorreta. O esperado para indisponibilidade é 503 com mensagem segura. |
| Alta | Falha do banco no cadastro e no filtro JWT sem tratamento específico | A exceção escapou dos testes; nenhum handler converteu a falha em 503. O status final em servidor real depende também do despacho de erro do contêiner, não reproduzido pelo MockMvc. |
| Alta | Sem rate limiting na aplicação | Foram feitas 12 tentativas inválidas consecutivas de login e 12 de cadastro de e-mail duplicado, sem 429 e sem interromper consultas ao repositório. Fontes e POM não contêm limitador, janela de bloqueio ou política de tentativas. Limites de um proxy externo não foram avaliados. |
| Alta | DTOs sem restrições de validação | Apesar de @Valid, os records não usam @NotBlank, @Email ou @Size. Cadastro com e-mail inválido, campos vazios e senha de um caractere retornou 200 e chegou ao save simulado. |
| Alta | JWT inválido ou expirado deixa exceção escapar | Ambos lançaram JWTVerificationException. TokenService captura JWTCreationException na verificação; SecurityFilter não transforma essas falhas em 401. |
| Média | JWT válido de usuário excluído causa NullPointerException | Quando findByLogin retorna null, SecurityFilter chama user.getAuthorities(). O esperado é rejeição controlada. |
| Média | Validade do token depende do fuso do servidor | Com a JVM em UTC, o token recebeu aproximadamente cinco horas de validade, embora o código declare duas. LocalDateTime.now() é convertido com offset fixo -03:00. |
| Média | Credenciais incorretas e acesso anônimo retornam 403 | Confirmado pela cadeia de segurança. Padronizar 401 para falha/ausência de autenticação permite distinguir de falta de permissão. |

Funcionaram nos testes: login válido retorna token e identificador; senha é armazenada como hash BCrypt; e-mail duplicado é rejeitado; rota protegida bloqueia acesso anônimo.

Outras inconsistências encontradas por inspeção, sem alteração:

- SecurityConfigurations restringe POST /items a ADMIN, mas o cadastro real usa POST /items/create. A regra específica não corresponde ao endpoint usado.
- Requisitos pedem telefone opcional; o backend o declara obrigatório e único. O formulário ainda exige telefone para manter compatibilidade.
- Aceite de termos e tamanho mínimo da senha são verificados na tela, mas não são impostos pela API.
- ItemController.parseStatus converte FOUND/ENCONTRADO para RECUPERADO. O backend perde a distinção entre encontrado e recuperado. A tradução visual respeita o status recebido e não tenta adivinhar o significado perdido.
- Não foram testados concorrência no PostgreSQL, implantação real, proxy externo ou dispositivos móveis.

## Correções do front-end

Guias: requisitos.md e PLANO_DE_TAREFAS.md.

- Categorias em português no formulário, na lista e nos detalhes, preservando códigos da API e tratando os aliases DOCUMENTO e OTHERS.
- Busca usa categorias traduzidas e ignora diferenças de acentuação.
- Status traduzidos nos detalhes e identificação de RECUPERADO no contador.
- Data/hora em DD/MM/AAAA HH:mm no formulário, na lista e nos detalhes. Validação de campo vazio, formato, dias inexistentes, anos bissextos e horários inválidos antes de criar local ou item.
- Envio em ISO local sem converter o horário digitado para UTC. O contrato atual é LocalDateTime. O campo combinado continua solicitando data e hora; o horário opcional para perda previsto nos requisitos ainda precisa de definição de representação no contrato da API.
- Login usa a configuração de URL do cadastro, incluindo EXPO_PUBLIC_API_URL e endereço do emulador Android.
- Mensagens em português para falha de conexão, indisponibilidade 5xx, excesso de tentativas 429 e cadastro duplicado. Não são exibidos corpos HTML/JSON brutos de erro.
- Como o backend usa 403 também em falhas do banco, esse status recebe mensagem genérica sem afirmar que a senha está errada. O cliente não consegue identificar a indisponibilidade com precisão enquanto a API não a distinguir.
- Removidos logs que exibiam o token JWT.
- Listagem ignora respostas depois de desmontar a tela; efeito tem dependências explícitas e carregamento pode ser repetido.
- Configurados ESLint e comando de testes, com dependências de desenvolvimento escolhidas pelo Expo. Nenhuma dependência de runtime adicionada.

## Validação

- Auditoria isolada da autenticação: **15 testes, zero falhas**.
- Parser de data do backend: **4 testes, zero falhas**.
- Front-end: **15 testes, zero falhas**, incluindo simulações de fetch e Android.
- Checagem de tipos dos serviços e utilitários alterados: passou.
- Exportação web Expo: gerada com sucesso. Verifica empacotamento; não substitui teste visual ou em Android/iOS.
- Lint: passou, sem erros ou avisos.

Comandos a partir da raiz:

    mvn -o test '-Dtest=DateTimeParserTest'
    mvn -o -f target/auth-audit/pom.xml test
    node --test mobile/tests/frontend.test.mjs

Na pasta mobile:

    npm run lint
    npm test
    npx --no-install tsc --noEmit --allowJs --checkJs --skipLibCheck --target ES2022 --module preserve --noImplicitAny false --types node utils/itemPresentation.js services/authErrors.js services/authService.js
    npx --no-install expo export --platform web --output-dir dist-audit

O projeto JavaScript não possui tsconfig.json; tsc --noEmit sozinho mostra a ajuda e não verifica arquivos. A checagem acima limita-se aos serviços e utilitários alterados, com as opções explícitas indicadas.

Os testes Java de auditoria e seu POM estão em target/auth-audit/, separados dos fontes do backend. São artefatos locais temporários, ignorados pelo Git, removidos por mvn clean. O resultado detalhado está em target/auth-audit/target/surefire-reports/. Os testes do front-end permanecem em mobile/tests/frontend.test.mjs.

A exclusão de TestController.java já estava presente no workspace e foi preservada.
