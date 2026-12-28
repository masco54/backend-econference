# Banco de dados

## Migrations (Flyway)

Local: `modulo-aplicacao/src/main/resources/db/migration/`

| Versão | Arquivo | Conteúdo |
|--------|---------|----------|
| V1 | `V1__criar_schema_inicial.sql` | Baseline consolidado: schemas `autenticacao` (usuários, papéis, tokens, sessões) e `evento` (eventos, modalidades de inscrição) |

| V2 | `V2__site_inscricao_equipe.sql` | Aditiva: site do evento (`tema_site`, `endereco_site`), período de inscrição, `vagas_ocupadas` em modalidades, `enderecos_publicados`, `convites_organizador`, `inscricoes`, `noticias`, `paginas`, `imagens_site`, `auditoria_equipe` (SPEC-DEC-13) |

Regras:

- V1 é a única migration. Ainda não há produção, então ela pode ser reescrita; após qualquer ambiente real, não altere V1 (muda o checksum do Flyway).
- Para nova mudança de schema após esse ponto, crie `V2__...sql` com versão maior.
- Nome de tabela e coluna deve bater com `@Table`, `@Column`, `@JoinColumn` e `@CollectionTable` nas entidades.

## Perfis

- Padrão: PostgreSQL 17 em `jdbc:postgresql://localhost:5432/econference` (`docker-compose.yml`), com schemas `autenticacao` e `evento` (Flyway: `spring.flyway.schemas`).
- Local (`local`): H2 em arquivo `./armazenamento/h2/econference`, com `MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`, para rodar sem Docker. As migrations V1 são as mesmas.
- Testes de integração: PostgreSQL via Testcontainers (`application-test.yml`, URL `jdbc:tc:postgresql:17-alpine:///econference`).
- Todos os perfis usam `ddl-auto: validate`.

## Entidades

- Entidades JPA e repositórios ficam em `modulo-autenticacao` (`adaptador.saida.persistencia`, `dominio`).
- Herdam de `EntidadeBase` (`modulo-utilitario`).
- Após renomear colunas, rode `mvn -B -DskipTests package` e suba a aplicação para validar o schema.
