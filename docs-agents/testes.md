# Testes

## Onde estão

- Testes de integração: `modulo-aplicacao/src/test/java/com/econference/application/*IT.java`
  - `AutenticacaoControladorIT`
  - `ExecutorBootstrapAdminIT`
  - `EventRequestMigrationIT` e `EventRequestMigrationPostgresIT`: **obsoletos**. Testam tabelas de evento já removidas. Não use como referência. Confirme antes de removê-los.
- Teste unitário: `modulo-autenticacao/src/test/java/com/econference/autenticacao/adaptador/saida/email/ModelosEmailTest.java`.
- Configuração de teste: `modulo-aplicacao/src/test/resources/application-test.yml` (H2 em memória, `ddl-auto: validate`, Flyway ativo).
- Pendente: `EventRequestMigrationIT.java` e `EventRequestMigrationPostgresIT.java` são resquícios do módulo `mod-event` removido. Confirmar com o responsável antes de excluí-los.

## Comandos

```powershell
# Compilar main e testes (verificado)
mvn -B -q clean test-compile

# Suíte padrão (Surefire). Não verificado; confirme o resultado ao rodar.
mvn -B test

# Uma classe específica (não verificado)
mvn -B -pl modulo-aplicacao -Dtest=AutenticacaoControladorIT test
```

## Pontos de atenção

- Não há plugin Failsafe configurado, então `*IT` pode não rodar em `mvn verify`. Confirme antes de depender disso.
- Testes `*PostgresIT` usam Testcontainers e exigem Docker ativo.
- O Hibernate valida o schema (`ddl-auto: validate`). Divergência entre entidade e migration falha o boot e os testes.
