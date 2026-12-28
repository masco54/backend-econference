# Configuração

## Arquivos

- `modulo-aplicacao/src/main/resources/application.yml`: perfil padrão e grupo `production` (inclui `postgres`).
- `modulo-aplicacao/src/main/resources/application-postgres.yml`: datasource PostgreSQL (padrão, via `spring.profiles.default`).
- `modulo-aplicacao/src/main/resources/application-local.yml`: datasource H2 em arquivo (`./armazenamento/h2/econference`, `MODE=PostgreSQL`) e console em `/h2-console`. Ativação: `-Dspring-boot.run.profiles=local`, `--spring.profiles.active=local` ou `SPRING_PROFILES_ACTIVE=local`.
- `modulo-aplicacao/src/main/resources/application-production.yml`: produção. CORS usa a variável `CORS_ALLOWED_ORIGINS`.
- `modulo-aplicacao/src/main/resources/logback-spring.xml`: configuração de logs.
- `modulo-aplicacao/src/test/resources/application-test.yml`: testes.

## Variáveis de ambiente relevantes

- SMTP: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` (ver README).
- Bootstrap de administrador: `BOOTSTRAP_ADMIN_ENABLED`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, `BOOTSTRAP_ADMIN_FIRST_NAME`, `BOOTSTRAP_ADMIN_LAST_NAME`, `BOOTSTRAP_ADMIN_PHONE`.
- CORS: `app.cors.allowed-origins` (padrão `http://localhost:4200` em `ConfiguracaoCors` e `ConfiguracaoSeguranca`).
- JWT: `app.jwt.*`.

## Pontos de atenção

- Perfis: `spring.profiles.default: postgres` só vale quando nenhum perfil está ativo. A variável correta é `SPRING_PROFILES_ACTIVE` (`SPRING_PROFILE` é ignorada).

- Porta padrão: `8080`. Se aparecer "Port 8080 was already in use", finalize o processo Java antigo.
- `application.yml` contém valores padrão de desenvolvimento (senha do administrador bootstrap, segredo JWT e senha SMTP). Não use em produção. Ver `docs-agents/seguranca.md`.
