# AGENTS.md

Guia operacional para agentes de IA neste repositório. Mantenha este arquivo curto; detalhes ficam em `docs-agents/`.

## Projeto

Backend **eConference**: monólito modular (Spring Boot) com o módulo de autenticação em refatoração. Escopo atual: somente `modulo-autenticacao` e suas dependências. Nomes de módulos, pacotes, classes, tabelas e colunas estão em **português brasileiro (pt-BR)**.

## Tecnologias (confirmadas no código)

- Java 24, Maven multi-módulo, Spring Boot 3.4.4 (`pom.xml`).
- Spring Web, Spring Data JPA, Spring Security (JWT), Spring Validation, Spring Mail, Spring Actuator.
- Flyway (migrations em `db/migration`), H2 (perfil padrão), PostgreSQL 17 (perfil `postgres`, `docker-compose.yml`).
- Lombok, Testcontainers, spring-boot-starter-test.

## Estrutura

| Caminho | Papel |
|---------|-------|
| `modulo-utilitario/` | Kernel compartilhado (entidade base, exceções, contratos) |
| `modulo-autenticacao/` | Cadastro, login, JWT, senha, usuários |
| `modulo-aplicacao/` | Ponto de entrada (`@SpringBootApplication`), config, migrations, testes de integração |
| `docs/postman/` | Coleção Postman e ambiente local |
| `docs-agentes/` | Pasta existente e **vazia**; ver nota abaixo |
| `docker-compose.yml` | PostgreSQL local |

## Comandos verificados

```powershell
# Compilar sem testes (gera o jar em modulo-aplicacao\target)
mvn -B -DskipTests package

# Compilar main e testes
mvn -B -q clean test-compile

# Executar o jar (H2 em memória, perfil padrão)
java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar

# Executar com PostgreSQL (requer `docker compose up -d`)
java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres

# Health check
curl http://localhost:8080/api/v1/autenticacao/saude
```

- Não existe `mvnw` na raiz; o README cita `./mvnw`, que está desatualizado. Use `mvn`.
- **Lint/formatação:** não configurados (sem spotless, checkstyle, PMD ou SpotBugs nos POMs).
- **Testes:** ver `docs-agents/testes.md`. Confirmar o comando de teste antes de afirmar que ele roda.

## Fluxo recomendado

1. **Analisar:** leia `RULES.md` (ausente hoje), depois este arquivo e o `docs-agents/` relevante.
2. **Implementar:** mudanças pequenas e cirúrgicas, no módulo correto. A migration `V1` é o baseline consolidado (sem produção); após ambiente real, não a edite e crie nova versão.
3. **Validar:** rode `mvn -B -q clean test-compile`. Para mudanças de runtime, gere o jar e suba a aplicação, consultando o health check.
4. **Reportar:** liste arquivos alterados, comandos executados e o que não foi validado.

## Documentos sob demanda

Carregue **somente** o documento relevante à tarefa atual. Nunca carregue todos de uma vez.

| Tarefa | Documento |
|--------|-----------|
| Entender módulos, camadas e dependências entre módulos | `docs-agents/arquitetura.md` |
| Nomear pacotes, classes, endpoints ou mensagens | `docs-agents/convenções.md` |
| Escrever ou rodar testes | `docs-agents/testes.md` |
| Alterar tabelas, colunas, entidades JPA ou migrations | `docs-agents/database.md` |
| Alterar `application*.yml`, perfis, variáveis de ambiente | `docs-agents/configuração.md` |
| Mexer em JWT, senha, cookies, CORS, credenciais padrão | `docs-agents/seguranca.md` |
| Atualizar README, Postman ou documentação técnica | `docs-agents/techdoc.md` |

## Precedência

1. **`RULES.md`** é a fonte de governança, segurança e limites de atuação. **Ausente**: não existe no repositório. Não invente regras; peça ao responsável para criá-lo.
2. **`AGENTS.md`** é o roteador operacional e prevalece sobre os documentos técnicos quanto a fluxo e comandos.
3. **`docs-agents/*.md`** detalham aspectos técnicos. Conflitos com `RULES.md` são resolvidos a favor de `RULES.md`.
4. **`README.md`** é documentação de uso e pode estar desatualizada; prefira os comandos verificados acima.

## Pendências

- Criar `RULES.md`.
- Confirmar se `docs-agentes/` (vazia, sem acento e com nome diferente) deve ser removida, para evitar confusão com `docs-agents/`.
- Confirmar a estratégia de testes de integração (`*IT`), que não tem plugin Failsafe configurado.
