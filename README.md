# eConference Backend

Monólito modular com Spring Boot 3.4 + Java 24.

## Módulos

| Módulo | Descrição |
|--------|-----------|
| `modulo-utilitario` | Kernel compartilhado: entidade base, exceções, config |
| `modulo-autenticacao` | Autenticação, JWT, usuários |
| `application` | Ponto de entrada – monta os módulos |

## Rodar local (PostgreSQL via Docker)

```bash
docker compose up -d
mvn spring-boot:run -pl modulo-aplicacao
```

Ao subir localmente, a aplicação cria um usuário administrador bootstrap se ele ainda não existir:

- email: `admin@econference.local`
- senha: `Admin@123`

Você pode sobrescrever ou desabilitar esse bootstrap via variáveis de ambiente:

- `BOOTSTRAP_ADMIN_ENABLED=false`
- `BOOTSTRAP_ADMIN_EMAIL=...`
- `BOOTSTRAP_ADMIN_PASSWORD=...`
- `BOOTSTRAP_ADMIN_FIRST_NAME=...`
- `BOOTSTRAP_ADMIN_LAST_NAME=...`
- `BOOTSTRAP_ADMIN_PHONE=...`

Se já existir um usuário com o mesmo email, o bootstrap apenas garante os papéis `ADMINISTRADOR` e `PARTICIPANTE` e marca o email como verificado; a senha configurada vale para a primeira criação.

## Rodar local com H2 (sem Docker)

```bash
mvn spring-boot:run -pl modulo-aplicacao -Dspring-boot.run.profiles=local
```

O banco H2 fica em arquivo em `modulo-aplicacao/armazenamento/h2/` (perfil `local`, `application-local.yml`).

## Rodar local com PostgreSQL (padrão)

```bash
docker compose up -d
mvn spring-boot:run -pl modulo-aplicacao
```

Configuração em `application-postgres.yml`. O perfil `production` inclui `postgres` automaticamente.

## Build

```bash
mvn -B clean package
```

## Endpoints de health por módulo

- `GET /api/v1/autenticacao/saude`

## Módulo Auth — Fluxo de Autenticação

### Endpoints

| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/v1/autenticacao/registrar` | Cadastro de usuário | Não |
| POST | `/api/v1/autenticacao/verificar-email` | Verificação de email | Não |
| POST | `/api/v1/autenticacao/reenviar-verificacao` | Reenviar email de verificação | Não |
| POST | `/api/v1/autenticacao/entrar` | Login (retorna cookie `auth_token`) | Não |
| POST | `/api/v1/autenticacao/sair` | Logout (invalida sessão + limpa cookie) | Sim |
| GET | `/api/v1/autenticacao/eu` | Dados do usuário autenticado | Sim |
| POST | `/api/v1/autenticacao/senha/esquecida` | Solicitar reset de senha | Não |
| POST | `/api/v1/autenticacao/senha/redefinir` | Redefinir senha com token | Não |
| POST | `/api/v1/autenticacao/senha/alterar` | Alterar senha (autenticado) | Sim |
| GET | `/api/v1/usuarios/{userId}` | Perfil público do usuário | Sim |
| PATCH | `/api/v1/usuarios/{userId}` | Atualizar próprio perfil | Sim |
| GET | `/api/v1/usuarios/eu/papeis` | Papéis do usuário autenticado | Sim |

### Autenticação via Cookie

- O login retorna um `Set-Cookie: auth_token=<jwt>; HttpOnly; Secure; SameSite=Lax`.
- Requisições autenticadas devem enviar `withCredentials: true`.
- O logout limpa o cookie e invalida a sessão no servidor.

### Papéis Disponíveis

`PARTICIPANTE`, `ORGANIZADOR`, `REVISOR`, `ADMINISTRADOR`

### Configuração SMTP

Variáveis de ambiente necessárias para envio de email:

| Variável | Descrição |
|----------|-----------|
| `MAIL_HOST` | Servidor SMTP |
| `MAIL_PORT` | Porta SMTP (ex: 465) |
| `MAIL_USERNAME` | Usuário SMTP |
| `MAIL_PASSWORD` | Senha SMTP |
