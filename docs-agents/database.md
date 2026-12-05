# Banco de dados

## Migrations (Flyway)

Local: `modulo-aplicacao/src/main/resources/db/migration/`

| Versão | Arquivo | Conteúdo |
|--------|---------|----------|
| V1 | `V1__create_initial_schema.sql` | Tabela `users` (já aplicada, **não editar**) |
| V2 | `V2__refactor_auth_schema.sql` | Tabelas de autenticação (já aplicada, **não editar**) |
| V3 | `V3__renomear_tabelas_colunas_pt.sql` | Renomeia tabelas e colunas para pt-BR (`ALTER TABLE ... RENAME`) |

Regras:

- Nunca altere V1 ou V2. Mudar o conteúdo quebra o checksum do Flyway.
- Para nova mudança de schema, crie `V4__...sql` com versão maior.
- Nome de tabela e coluna deve bater com `@Table`, `@Column`, `@JoinColumn` e `@CollectionTable` nas entidades.

## Perfis

- Padrão: H2 em memória (`jdbc:h2:mem:econference`).
- `postgres`: `jdbc:postgresql://localhost:5432/econference`, usuário e senha `econference` (`docker-compose.yml`). Confirme credenciais antes de usar fora de desenvolvimento.
- Ambos usam `ddl-auto: validate`.

## Entidades

- Entidades JPA e repositórios ficam em `modulo-autenticacao` (`adaptador.saida.persistencia`, `dominio`).
- Herdam de `EntidadeBase` (`modulo-utilitario`).
- Após renomear colunas, rode `mvn -B -DskipTests package` e suba a aplicação para validar o schema.
