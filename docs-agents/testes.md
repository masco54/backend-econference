# Testes

## Onde estão

- Testes de integração (Failsafe): `modulo-aplicacao/src/test/java/com/econference/application/*IT.java`
  - `AutenticacaoControladorIT`, `CriacaoRapidaControladorIT`, `EventoControladorIT`, `ExecutorBootstrapAdminIT`, `MigracaoV1IT`.
  - `MatrizAcessoGestaoIT`: matriz principal × convidado aceito × revogado × estranho × admin nas rotas de gestão do evento, além de CSRF 403 em escrita.
- Testes unitários (Surefire, `*Test.java`):
  - `modulo-autenticacao`: `ModelosEmailTest`, `ServicoJwtTest`.
  - `modulo-evento`: `ChecklistPublicacaoTest`, `DadosModalidadeTest`, `ServicoChecklistPublicacaoTest`, `ServicoEncerramentoAutomaticoTest`.
- Configuração de teste: `modulo-aplicacao/src/test/resources/application-test.yml` (PostgreSQL via Testcontainers, `ddl-auto: validate`, Flyway ativo).

## Comandos

```powershell
# Compilar main e testes
mvn -B -q clean test-compile

# Testes unitários (Surefire, *Test.java). Não exige Docker.
mvn -B test

# Testes de integração (Failsafe, *IT.java) e tudo. Exige Docker ativo.
mvn -B verify

# Uma classe específica de integração
mvn -B -pl modulo-aplicacao -Dit.test=AutenticacaoControladorIT verify
```

Última execução (S36, Docker 28.5.1 ativo): `mvn -B test` com 45 testes unitários, BUILD SUCCESS; `mvn -B verify` com 166 testes (45 unitários + 121 `*IT`), BUILD SUCCESS. O comando `-Dit.test=...` não foi verificado.

## Pontos de atenção

- O Failsafe está configurado em `modulo-aplicacao/pom.xml`. `*IT` só roda em `mvn verify` (não em `mvn test`).
- Testes `*IT` usam Testcontainers e exigem Docker ativo. Sem Docker, `mvn verify` não pode ser usado como validação.
- O Hibernate valida o schema (`ddl-auto: validate`). Divergência entre entidade e migration falha o boot e os testes.

