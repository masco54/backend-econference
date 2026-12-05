# Segurança

Governança e limites de atuação estão em `RULES.md` (**ausente**). Este documento cobre apenas evidências técnicas do código.

## Evidências

- Autenticação por JWT em cookie `auth_token`, com filtro `FiltroAutenticacaoJwt` e serviço `ServicoJwt` (`modulo-autenticacao`).
- Hash de senha com `BCryptPasswordEncoder` (`ConfiguracaoSeguranca`).
- Sessões invalidadas no logout (README).
- Cookie com `HttpOnly; Secure; SameSite=Lax` (README). Requisições autenticadas exigem `withCredentials: true`.

## Riscos a tratar

- `application.yml` contém credenciais e segredos padrão: senha do administrador bootstrap, segredo JWT e senha SMTP. **Não copie esses valores** para outros arquivos. Recomende trocá-los por variáveis de ambiente.
- Ao mudar config de cookie ou CORS, valide com o frontend.

## Regra prática

Nunca commite segredos reais. Use variáveis de ambiente. Se encontrar um segredo no código, reporte ao responsável sem reproduzi-lo na resposta.
