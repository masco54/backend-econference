# S13 — Prorrogação

## Escopo
- PUT `/api/v1/eventos/{eventoId}/periodo-inscricao/prorrogacao` (SPEC-API-10). Vale em RASCUNHO e PUBLICADO.
- Regras: posterior ao término, `<=` início do evento (SPEC-RN-11, 32, 33).
- Erros: `400 PERIODO_INVALIDO` (inclusive sem término gravado), `400 PRORROGACAO_NO_PASSADO` (checado antes da antecipação), `409 PRORROGACAO_ANTECIPADA` (só em publicado, valor menor que o atual), `409 EVENTO_SEM_DATA_INICIO`, `409 EVENTO_ENCERRADO` (SPEC-ERR-07, 18, 19).
- Sem remoção de prorrogação.

## Arquivos
- `modulo-evento`: `dominio/Evento.java` (`definirProrrogacao`), `aplicacao/porta/entrada/CasoUsoPeriodoInscricao.java` (`alterarProrrogacao`), `aplicacao/servico/ServicoPeriodoInscricao.java`, `adaptador/entrada/web/ControladorPeriodoInscricao.java` (rota `/prorrogacao`), `dto/requisicao/RequisicaoProrrogacao.java` (novo).
- Testes: `PeriodoInscricaoTest.java` (+4 unitários); `modulo-aplicacao/.../PeriodoInscricaoIT.java` (+1 IT: adiar em publicado; antecipar devolve 409).
- Nenhuma migração nova.

## Validação
- C1 OK. C2 BUILD SUCCESS (22 testes do módulo evento).
- C3: primeira execução falhou com "The forked VM terminated without properly saying goodbye" (falha transitória no fork do failsafe, sem asserção falha). Reexecução com o mesmo comando: BUILD SUCCESS, 107 testes (log `13-c3b.log`; primeira tentativa em `13-c3.log`).
- C4: package OK; jar com profile local; `/api/v1/autenticacao/saude` = 200; processo parado por PID.

## Próximo passo
S14 conforme `docs-specs\implementation-slices.md`.
