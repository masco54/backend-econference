# eConference Backend

Monólito modular com Spring Boot 3.4 + Java 24.

## Módulos

| Módulo | Descrição |
|--------|-----------|
| `shared` | Kernel compartilhado: entidade base, exceções, config |
| `mod-auth` | Autenticação, JWT, usuários |
| `application` | Ponto de entrada – monta os módulos |

## Rodar local (H2 em memória)

```bash
./mvnw spring-boot:run -pl application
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

Se já existir um usuário com o mesmo email, o bootstrap apenas garante os papéis `ADMIN` e `PARTICIPANT` e marca o email como verificado; a senha configurada vale para a primeira criação.

## Rodar local com PostgreSQL

```bash
docker compose up -d
./mvnw spring-boot:run -pl application -Dspring-boot.run.profiles=postgres
```

## Build

```bash
./mvnw clean package
```

## Endpoints de health por módulo

- `GET /api/v1/auth/health`

## Módulo Auth — Fluxo de Autenticação

### Endpoints

| Método | Rota | Descrição | Auth |
|--------|------|-----------|------|
| POST | `/api/v1/auth/register` | Cadastro de usuário | Não |
| POST | `/api/v1/auth/verify-email` | Verificação de email | Não |
| POST | `/api/v1/auth/resend-verification` | Reenviar email de verificação | Não |
| POST | `/api/v1/auth/login` | Login (retorna cookie `auth_token`) | Não |
| POST | `/api/v1/auth/logout` | Logout (invalida sessão + limpa cookie) | Sim |
| GET | `/api/v1/auth/me` | Dados do usuário autenticado | Sim |
| POST | `/api/v1/auth/password/forgot` | Solicitar reset de senha | Não |
| POST | `/api/v1/auth/password/reset` | Redefinir senha com token | Não |
| POST | `/api/v1/auth/password/change` | Alterar senha (autenticado) | Sim |
| GET | `/api/v1/users/{userId}` | Perfil público do usuário | Sim |
| PATCH | `/api/v1/users/{userId}` | Atualizar próprio perfil | Sim |
| GET | `/api/v1/users/me/roles` | Papéis do usuário autenticado | Sim |

### Autenticação via Cookie

- O login retorna um `Set-Cookie: auth_token=<jwt>; HttpOnly; Secure; SameSite=Lax`.
- Requisições autenticadas devem enviar `withCredentials: true`.
- O logout limpa o cookie e invalida a sessão no servidor.

### Papéis Disponíveis

`PARTICIPANT`, `ORGANIZER`, `REVIEWER`, `ADMIN`

### Configuração SMTP

Variáveis de ambiente necessárias para envio de email:

| Variável | Descrição |
|----------|-----------|
| `MAIL_HOST` | Servidor SMTP |
| `MAIL_PORT` | Porta SMTP (ex: 465) |
| `MAIL_USERNAME` | Usuário SMTP |
| `MAIL_PASSWORD` | Senha SMTP |
