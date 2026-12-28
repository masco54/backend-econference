# AGENTS.md

Guia operacional para agentes de IA neste repositório. Mantenha este arquivo curto; detalhes ficam em `docs-agents/`.

## Projeto

Backend **eConference**: monólito modular Maven (Spring Boot) com API REST para cadastro, login e gestão de usuários (`modulo-autenticacao`) e para eventos (`modulo-evento`). Escopo de alteração segue `RULES.md` §1: `modulo-autenticacao` e suas dependências. Nomes de módulos, pacotes, classes, tabelas e colunas estão em **português brasileiro (pt-BR)**. Não há frontend neste repositório (ver Pendências).

## Tecnologias (confirmadas no código)

- Java 24, Maven multi-módulo, parent `spring-boot-starter-parent` 3.4.4 (`pom.xml`).
- Spring Web, Spring Data JPA, Spring Security (JWT em cookie `auth_token`, CSRF por token), Spring Validation, Spring Mail, Spring Actuator e agendamento por cron (`app.evento.encerramento.cron`, `application.yml`).
- Flyway (`modulo-aplicacao/src/main/resources/db/migration`). PostgreSQL 17 no perfil padrão (`docker-compose.yml`); H2 em arquivo no perfil `local` (dependência `runtime` em `modulo-aplicacao/pom.xml`).
- Lombok, spring-boot-starter-test (JUnit 5, Mockito), Testcontainers (PostgreSQL, testes `*IT`), maven-failsafe-plugin (`modulo-aplicacao/pom.xml`).


## Estrutura

| Caminho | Papel |
|---------|-------|
| `modulo-utilitario/` | Kernel compartilhado (entidade base, exceções, contratos) |
| `modulo-autenticacao/` | Cadastro, login, JWT, senha, usuários |
| `modulo-evento/` | Eventos, modalidades de inscrição, checklist de publicação, encerramento automático |
| `modulo-aplicacao/` | Ponto de entrada (`@SpringBootApplication`), `application*.yml`, migrations, testes de integração |
| `docs-agents/` | Documentos técnicos carregados sob demanda |
| `docs-specs/` | Plano de implementação por slices (módulo de evento) |
| `docs/postman/` | Coleção e ambiente Postman |
| `docker-compose.yml` | PostgreSQL local |
| `RULES.md`, `AGENTS.md`, `README.md` | Governança, roteador operacional e documentação de uso |
| `armazenamento/` | Gerado em execução (H2 e logos); ignorado pelo git |

## Comandos verificados

Execute na raiz do repositório (PowerShell). Usado nesta revisão: `package`, `test` e o jar com `local` e health check.

```powershell
# Compilar sem testes (gera o jar em modulo-aplicacao\target)
mvn -B -DskipTests package

# Testes unitários (Surefire, *Test.java)
mvn -B test

# Compilar main e testes
mvn -B -q clean test-compile

# Executar com H2 em arquivo (sem Docker; perfil local)
java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar --spring.profiles.active=local

# Executar com PostgreSQL (perfil padrão; requer Docker)
docker compose up -d
java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar

# Health check
curl http://localhost:8080/api/v1/autenticacao/saude
```

- Alternativa documentada no README: `mvn spring-boot:run -pl modulo-aplicacao -Dspring-boot.run.profiles=local`.
- Testes de integração (`*IT`, Failsafe): `mvn -B verify`. Exigem Docker; não foram executados nesta revisão, pois o Docker não está disponível. Detalhes em `docs-agents/testes.md`.
- Não existe `mvnw` na raiz: use `mvn`. O README cita `./mvnw`, que está desatualizado.
- **Lint/formatação:** não configurados (sem spotless, checkstyle, PMD ou SpotBugs nos POMs).
- Use `clean` após renomear pacotes, classes ou migrations (RULES §8).

## Fluxo recomendado

1. **Analisar:** leia `RULES.md`, depois este arquivo e somente o documento da tabela abaixo que se aplica à tarefa. Defina antes de editar qual comando prova que a mudança funciona (RULES §9).
2. **Implementar:** mudanças pequenas e cirúrgicas, no módulo correto e dentro do escopo de `RULES.md` §1. A migration `V1` é a única até o momento; após ambiente real, não a edite e crie `V2__...` (`docs-agents/database.md`).
3. **Validar:** rode `mvn -B test` e `mvn -B -q clean test-compile`. Para mudanças de runtime, gere o jar e consulte o health check. `mvn -B verify` exige Docker.
4. **Reportar:** liste arquivos alterados, comandos executados e resultados, e o que não foi validado (RULES §8).

## Documentos sob demanda

Carregue **somente** o documento relacionado à tarefa atual. Nunca carregue todos de uma vez; os arquivos de `docs-agents/` não são lidos por padrão.

| Tarefa | Documento |
|--------|-----------|
| Entender módulos, camadas e dependências entre módulos | `docs-agents/arquitetura.md` |
| Nomear pacotes, classes, endpoints ou mensagens; commits | `docs-agents/convenções.md` |
| Escrever ou rodar testes | `docs-agents/testes.md` |
| Alterar tabelas, colunas, entidades JPA ou migrations | `docs-agents/database.md` |
| Alterar `application*.yml`, perfis, variáveis de ambiente | `docs-agents/configuração.md` |
| Mexer em JWT, senha, cookies, CSRF, CORS, console H2 ou credenciais padrão | `docs-agents/seguranca.md` |
| Atualizar README, Postman ou documentação técnica | `docs-agents/techdoc.md` |
| Implementar slices do módulo de evento | `docs-specs/implementation-slices.md` (ler só a seção do slice, conforme o próprio plano) |

## Precedência

1. **`RULES.md`** é a fonte de governança, segurança e limites de atuação. Prevalece sobre este arquivo e sobre os demais em caso de conflito.
2. **`AGENTS.md`** é o roteador operacional e prevalece sobre os documentos técnicos quanto a fluxo e comandos.
3. **`docs-agents/*.md`** detalham aspectos técnicos. Conflitos com `RULES.md` são resolvidos a favor de `RULES.md`.
4. **`docs-specs/`** é plano de trabalho de um escopo específico. Não sobrepõe `RULES.md` nem este arquivo.
5. **`README.md`** é documentação de uso e pode estar desatualizada; prefira os comandos verificados acima.

## Pendências

- Escopo do `modulo-evento`: `RULES.md` §1 limita alterações a `modulo-autenticacao`, mas `docs-specs/implementation-slices.md` autoriza slices de evento. Confirmar antes de alterar esse módulo.
- `docs-specs/implementation-slices.md` está desatualizado: cita "H2 por padrão" e "Sem Failsafe". Hoje o padrão é PostgreSQL (`application.yml`, `spring.profiles.default`) e o Failsafe está em `modulo-aplicacao/pom.xml`. Atualização a cargo do dono do plano.
- Lint e formatação não configurados: confirmar se devem ser adicionados (adicionar dependência exige aprovação, RULES §5.2).
- Frontend (`front-econference`, citado em `docs-specs/`) não está neste repositório: confirmar onde estão os contratos de API para validação.

