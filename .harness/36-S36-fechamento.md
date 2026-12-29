# S36 - Fechamento e regressão

Concluído. C1 a C4 verdes com Docker 28.5.1 ativo. Commit: a registrar (ver `00-indice.md`).

## Arquivos alterados

- `modulo-aplicacao/src/test/java/com/econference/application/MatrizAcessoGestaoIT.java` (novo): 4 cenários com atores principal, convidado aceito, revogado, estranho e admin.
  - Rotas de organizador (GET evento, GET checklist, PUT evento): principal e convidado aceito recebem 200; os demais recebem 404 `NAO_ENCONTRADO`.
  - Rota de equipe (GET equipe): só principal recebe 200; convidado aceito recebe 403 `ACESSO_NEGADO`; os demais recebem 404.
  - Rotas administrativas (GET rascunhos-vencidos e DELETE evento): admin recebe 200 no GET; os demais recebem 403 `ACESSO_NEGADO`.
  - Escrita sem CSRF (PUT evento e POST `/convites/ativacao`) retorna 403.
- `docs-agents/testes.md`: lista o novo IT e registra a última execução de `test` e `verify`.
- `AGENTS.md`: a nota de Docker indisponível foi atualizada para o resultado do S36.

Nenhuma migração, rota, contrato, log ou dependência foi alterada. README, Postman e `docs-agents/seguranca.md` não precisaram de mudança, pois rotas e variáveis não mudaram.

## Comandos e resultados

| Cmd | Resultado |
|---|---|
| C1 `mvn -B -q clean test-compile` | exit 0; só avisos de JDK e Lombok |
| C2 `mvn -B test` | 45 testes unitários, 0 falhas, BUILD SUCCESS |
| C3 `mvn -B verify` | 166 testes (45 unitários e 121 `*IT`), 0 falhas, BUILD SUCCESS. Inclui `MatrizAcessoGestaoIT` com 4 testes |
| C4 `mvn -B -DskipTests package` | exit 0 |
| C4 boot | jar com `--spring.profiles.active=local`; `GET /api/v1/autenticacao/saude` retornou 200 `{"module":"autenticacao","status":"up"}`; processo encerrado pelo PID |

Logs de C2 e C3 não foram guardados em `.harness` (apenas os resultados acima).

Observação: a suíte gera avisos `MailSendException` (porta 1025) em testes existentes. Não são falhas e não foram alterados.

## Não validado

- Log novo sem e-mail, nome ou token: nenhuma linha de log nova foi adicionada, então o critério é atendido por construção. Não há teste automatizado de log.
- `DELETE /eventos/{id}` para admin: não asserido, pois o efeito de `excluirRascunhoVencido` em rascunho não vencido não foi verificado.
- Multipart (logo e imagens) e POST de publicação e encerramento: fora da matriz, por exigirem corpo ou pré-condições específicas. Estão cobertos por ITs existentes (`ImagemSiteIT`, `EventoControladorIT`, `AcessoEquipeEventoIT`).
- `-Dit.test=...`: não verificado.

## Source IDs

- SPEC-RNF-08: `docs-specs/site-inscricao-evento-spec.md:131` (contratos em português; códigos `ACESSO_NEGADO` e `NAO_ENCONTRADO` no teste).
- SPEC-SEG-03: `docs-specs/site-inscricao-evento-spec.md:471`; coberto por `MatrizAcessoGestaoIT.java:99`.
- SPEC-SEG-11: `docs-specs/site-inscricao-evento-spec.md:479`; sem logs novos.
- SPEC-TST-02: `docs-specs/site-inscricao-evento-spec.md:532`; coberto por `MatrizAcessoGestaoIT.java:56`, `:70`, `:82`.
- SPEC-TST-13: `docs-specs/site-inscricao-evento-spec.md:543`.
- SPEC-RSK-10 (aceito): `docs-specs/site-inscricao-evento-spec.md:594`.
- SPEC-RSK-11: `docs-specs/site-inscricao-evento-spec.md:595`; logging MDC existente não alterado.
- Segurança: `modulo-autenticacao/src/main/java/com/econference/autenticacao/configuracao/ConfiguracaoSeguranca.java:77` (`ACESSO_NEGADO`) e `:98-105` (permitAll e regras de admin).
- Autorização: `modulo-evento/src/main/java/com/econference/evento/aplicacao/servico/ServicoAcessoEvento.java:60` (exigirPrincipal) e `:77` (404).

## Pendências antes do lançamento

- PRD-QA-01, SPEC-QA-09 e SPEC-QA-19 (`docs-specs/site-inscricao-evento-spec.md:674`, `:437`, `:442`): listadas como pendências de lançamento, sem bloquear este slice.
- Risco aceito: política de privacidade provisória (SPEC-RSK-10, PRD-DEP-03), sem bloquear.

## Próximo passo

Revisar o commit e confirmar a política de privacidade definitiva antes do lançamento (SPEC-RSK-10). Depois, tratar SPEC-QA-09 e SPEC-QA-19.
