# Testes

## Onde estão

- Testes de integração: `modulo-aplicacao/src/test/java/com/econference/application/*IT.java`
  - `AutenticacaoControladorIT`
  - `ExecutorBootstrapAdminIT`
  - Os `EventRequestMigration*IT` foram removidos na S00 (falharam na linha de base; SPEC-DEC-06).
- Teste unitário: `modulo-autenticacao/src/test/java/com/econference/autenticacao/adaptador/saida/email/ModelosEmailTest.java`.
- Configuração de teste: `modulo-aplicacao/src/test/resources/application-test.yml` (PostgreSQL via Testcontainers, `ddl-auto: validate`, Flyway ativo).

## Comandos

```powershell
# Compilar main e testes
mvn -B -q clean test-compile

# Testes unitários (Surefire, *Test.java)
mvn -B test

# Testes de integração (Failsafe, *IT.java) e tudo. Exige Docker ativo.
mvn -B verify

# Uma classe específica de integração
mvn -B -pl modulo-aplicacao -Dit.test=AutenticacaoControladorIT verify
```

Linha de base (S00): Surefire 2 testes passando; Failsafe 7 testes passando (`AutenticacaoControladorIT` 6, `ExecutorBootstrapAdminIT` 1).

## Pontos de atenção

- O Failsafe está configurado em `modulo-aplicacao/pom.xml`. `*IT` só roda em `mvn verify` (não em `mvn test`).
- Testes `*IT` usam Testcontainers e exigem Docker ativo. Sem Docker, `mvn verify` não pode ser usado como validação.
- O Hibernate valida o schema (`ddl-auto: validate`). Divergência entre entidade e migration falha o boot e os testes.
