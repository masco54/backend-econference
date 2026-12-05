# Banco de dados

## Migrations (Flyway)

Local: `modulo-aplicacao/src/main/resources/db/migration/`

| Versão | Arquivo | Conteúdo |
|--------|---------|----------|
| V1 | `V1__criar_schema_inicial.sql` | Schema completo de autenticação em pt-BR (baseline consolidado) |

Regras:

- V1 é a única migration. Ainda não há produção, então ela pode ser reescrita; após qualquer ambiente real, não altere V1 (muda o checksum do Flyway).
- Para nova mudança de schema após esse ponto, crie `V2__...sql` com versão maior.
- Nome de tabela e coluna deve bater com `@Table`, `@Column`, `@JoinColumn` e `@CollectionTable` nas entidades.

## Perfis

- Padrão: H2 em memória (`jdbc:h2:mem:econference`).
- `postgres`: `jdbc:postgresql://localhost:5432/econference`, usuário e senha `econference` (`docker-compose.yml`). Confirme credenciais antes de usar fora de desenvolvimento.
- Ambos usam `ddl-auto: validate`.

## Entidades

- Entidades JPA e repositórios ficam em `modulo-autenticacao` (`adaptador.saida.persistencia`, `dominio`).
- Herdam de `EntidadeBase` (`modulo-utilitario`).
- Após renomear colunas, rode `mvn -B -DskipTests package` e suba a aplicação para validar o schema.
