# S01 - Schema V2

## Arquivos
- Criado: `modulo-aplicacao\src\main\resources\db\migration\V2__site_inscricao_equipe.sql` (aditivo; V1 intacta).
- Criado: `modulo-aplicacao\src\test\java\com\econference\application\MigracaoV2IT.java` (4 testes).
- Alterado: `docs-agents\database.md` (linha V2 na tabela de migrações).
- Criado: este handoff. Logs `.harness\01-*.log` não versionados (`*.log` ignorado).

## Tabelas e colunas criadas (schema `evento`, exceto indicação)
- `eventos`: `tema_site` (DEFAULT 'PADRAO'), `inscricao_inicio_utc`, `inscricao_termino_utc`, `inscricao_prorrogacao_utc`, `endereco_site` VARCHAR(60).
- `modalidades_inscricao`: `vagas_ocupadas` (DEFAULT 0) + `ck_modalidades_vagas_ocupadas`.
- Novas: `enderecos_publicados`, `convites_organizador` (+ índice `ix_convites_organizador_usuario_situacao`), `inscricoes` (+ `ix_inscricoes_evento_criado`), `noticias`, `paginas`, `imagens_site`, `auditoria_equipe` (sem FK).

## Decisões de interpretação (sem previsão explícita na SPEC §7)
- Colunas sem "nulo" na SPEC-DAD foram tratadas como NOT NULL (ex.: `inscricoes.primeiro_nome`, `sobrenome`, `token_semente`, `convites_organizador.enviado_em`).
- `inscricoes.evento_id` e `modalidade_id` com FK sem cascade (preserva inscrições, SPEC §14).
- `situacao` de convite sem `EXPIRADO` (SPEC-DAD-06 lista só PENDENTE, ACEITO, REVOGADO; expiração calculada pela aplicação).
- `criado_em` em `inscricoes` incluído porque o índice da SPEC-DAD-07 o usa.

## Validações (resultados reais)
- C1 `mvn -B -q clean test-compile`: exit 0.
- C2 `mvn -B test` está contido no C3 (unitários: exit 0 no verify).
- C3 `mvn -B verify`: BUILD SUCCESS. Unitários verdes; ITs 69 (inclui MigracaoV1IT 3 e MigracaoV2IT 4), 0 falhas. Log: `.harness\01-verify.log`.
- C4: `mvn -B -q -DskipTests package` exit 0; boot `--spring.profiles.active=local` aplicou `V2` no H2 (log: "now at version v2"); `GET /api/v1/autenticacao/saude` → 200 `{"module":"autenticacao","status":"up"}`; processo encerrado por PID 22352.
- Mensagens `MailSendException` no log do verify são de envio assíncrono em testes (porta 1025 sem servidor); não são falhas.

## Não validado
- PostgreSQL direto fora do Testcontainers (C3 usa Testcontainers PostgreSQL 17, portanto coberto).

## Próximo passo
- S02 (erros de entrada padronizados), dependência S00 ok.
