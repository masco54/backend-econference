# S12 — Período de inscrição no rascunho

## Escopo
- GET e PUT `/api/v1/eventos/{eventoId}/periodo-inscricao` (SPEC-API-08, 09).
- Regras de período: RN-10 a 13, RN-31 a 33; DEC-16 (PUBLICADO sem período aceita uma gravação com início e término; depois, 409 EVENTO_PUBLICADO_IMUTAVEL).
- Erros: PERIODO_INVALIDO (400, detalhes por campo), PRORROGACAO_NO_PASSADO (400), EVENTO_SEM_DATA_INICIO (409), EVENTO_ENCERRADO (409).
- Escrita usa o bloqueio pessimista do evento (SPEC-DEC-06).

## Arquivos
- `modulo-evento`: `dominio/PeriodoInscricao.java` (novo), `dominio/Evento.java` (campos e regras), `aplicacao/porta/entrada/CasoUsoPeriodoInscricao.java`, `aplicacao/servico/ServicoPeriodoInscricao.java`, `adaptador/entrada/web/ControladorPeriodoInscricao.java`, `dto/requisicao/RequisicaoPeriodoInscricao.java`, `dto/resposta/PeriodoInscricaoResposta.java`, `dto/mapeador/MapeadorEvento.java`.
- Testes: `modulo-evento/src/test/.../PeriodoInscricaoTest.java` (8 unitários); `modulo-aplicacao/src/test/.../PeriodoInscricaoIT.java` (3 ITs).
- Nenhuma migração nova (usa colunas da V2).

## Validação
- C1 `mvn -B -q clean test-compile`: exit 0.
- C2 `mvn -B test`: BUILD SUCCESS, 18 testes (log `12-c2.log`).
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 106 testes ITs+unit, 0 falhas (log `12-c3.log`).
- C4: package OK; jar com profile local; `/api/v1/autenticacao/saude` = 200; processo parado por PID.

## Pendências / observações
- A ordem entre PERIODO_INVALIDO e EVENTO_SEM_DATA_INICIO foi escolhida pelo domínio (formato antes de dependência de data); a SPEC não fixa essa ordem.
- `endereco_site` (V2) ainda não mapeado; fica para o slice do endereço do site.

## Próximo passo
S13 (prorrogação), conforme `docs-specs\implementation-slices.md` linha 319.
