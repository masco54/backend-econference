# Segurança

Governança e limites de atuação estão em `RULES.md`. Este documento cobre apenas evidências técnicas do código.

## Evidências

- Autenticação por JWT em cookie `auth_token`, com filtro `FiltroAutenticacaoJwt` e serviço `ServicoJwt` (`modulo-autenticacao`).
- O contexto JWT é armazenado apenas nos atributos da requisição; a aplicação continua stateless e não invalida o cookie CSRF a cada operação autenticada.
- Hash de senha com `BCryptPasswordEncoder` (`ConfiguracaoSeguranca`).
- Sessões invalidadas no logout (README).
- Cookie com `HttpOnly; Secure; SameSite=Lax` (README). Requisições autenticadas exigem `withCredentials: true`.
- CSRF por token (`ConfiguracaoSeguranca`): `CookieCsrfTokenRepository` com cookie `XSRF-TOKEN` legível pelo JavaScript e cabeçalho `X-XSRF-TOKEN`. `GET /api/v1/autenticacao/csrf` devolve `{ "cabecalho": "X-XSRF-TOKEN", "token": "..." }`. Escrita sem token retorna `403 CSRF_INVALIDO`, inclusive em endpoints públicos (teste em `AutenticacaoControladorIT`).
- Sem sessão, `AuthenticationEntryPoint` retorna `401 NAO_AUTENTICADO`; negação sem CSRF retorna `403 ACESSO_NEGADO`.
- `Retry-After` é exposto no CORS nos dois pontos de configuração (`ConfiguracaoSeguranca` e `ConfiguracaoCors`), coberto por `cors_expoeRetryAfterNaRespostaReal`.
- Testes de escrita enviam o token obtido em `GET /csrf` (cabeçalho e cookie `XSRF-TOKEN`).

- Console H2 (`/h2-console/**`): liberado em `ConfiguracaoSeguranca` (`permitAll` e ignorado pelo CSRF via `PathRequest.toH2Console()`). O console só existe no perfil `local`.

## Riscos a tratar

- `application.yml` contém credenciais e segredos padrão: senha do administrador bootstrap, segredo JWT e senha SMTP. **Não copie esses valores** para outros arquivos. Recomende trocá-los por variáveis de ambiente.
- Ao mudar config de cookie ou CORS, valide com o frontend.
- Não habilite o console H2 fora do perfil `local`; ele expõe acesso direto ao banco.

## Regra prática

Nunca commite segredos reais. Use variáveis de ambiente. Se encontrar um segredo no código, reporte ao responsável sem reproduzi-lo na resposta.
