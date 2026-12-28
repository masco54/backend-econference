# S08 - Reenviar e revogar convites

Status: concluído (C1, C2, C3 e C4 verdes).

## Arquivos alterados
- `modulo-evento\...\aplicacao\porta\entrada\CasoUsoGerenciarEquipe.java`: `reenviar(eventoId, conviteId)`, `revogar(eventoId, conviteId)`.
- `modulo-evento\...\aplicacao\porta\saida\PortaRepositorioConviteOrganizador.java` e adaptador/JPA: `buscarPorEventoEId`.
- `modulo-evento\...\dominio\ConviteOrganizador.java`: `revogar(agora)`. Reenvio reutiliza `reconvidar` (novo token, prazo de 7 dias, `enviadoEm` atual).
- `modulo-evento\...\aplicacao\servico\ServicoEquipe.java`: regras e auditoria REENVIADO/REVOGADO, log `convite_revogado`, publicação de `ConviteEquipeCriado` no reenvio (e-mail após commit).
- `modulo-evento\...\adaptador\entrada\web\ControladorEquipeEvento.java`: `POST .../equipe/convites/{conviteId}/reenvio` e `POST .../equipe/convites/{conviteId}/revogacao` (200, `ConviteResposta`).
- `modulo-aplicacao\src\test\...\AcessoEquipeEventoIT.java`: 6 casos novos.

## Regras
- Reenvio: só PENDENTE ou EXPIRADO (senão 409 `CONVITE_SITUACAO_INVALIDA`); evento encerrado 409 `EVENTO_ENCERRADO`.
- Revogação: PENDENTE, ACEITO ou EXPIRADO, inclusive em evento encerrado; já revogado 409 `CONVITE_SITUACAO_INVALIDA`.
- Principal only (convidado recebe 403 `ACESSO_NEGADO`). Revogado perde acesso na requisição seguinte (404), pois o acesso exige convite ACEITO. A conta e as criações não são alteradas.

## Validação
- C1 `mvn -B -q clean test-compile`: OK.
- C2 `mvn -B test`: 10 testes, BUILD SUCCESS (`.harness\08-c2-test.log`).
- C3 `mvn -B verify`: 92 testes (AcessoEquipeEventoIT 20/20), BUILD SUCCESS (`.harness\08-c3-verify.log`). Docker 28.5.1 disponível.
- C4 `package` + subida em `local` + `GET /api/v1/autenticacao/saude` 200; processo parado (`.harness\08-c4-*.log`).

## Source IDs
- SPEC-API-03/04, SPEC-RN-03/04/06/08/09, SPEC-ERR-05, SPEC-TST-01 (`docs-specs\site-inscricao-evento-spec.md`).

## Próximo passo
- S09 (consultar convite).
