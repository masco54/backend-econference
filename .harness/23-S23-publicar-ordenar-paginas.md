# S23 — Publicar e ordenar páginas

Status: implementado; IT direcionado (PaginaIT 6/6) verde; C3 completo registrado abaixo.

## Source IDs
- PRD-ESC-08, PRD-MET-01 (`specs-econference\specs-site-inscricao-evento\prd-site-inscricao-evento.md`)
- SPEC-RF-13, SPEC-API-26 a SPEC-API-28 (`docs-specs\site-inscricao-evento-spec.md`, linhas ~348–350), §12

## Arquivos
- `modulo-evento\...\dominio\Pagina.java`: `publicar(Instant)` (primeira publicação grava `publicadaEm`, republicar mantém), `despublicar()`, `posicionar(int)`.
- `modulo-evento\...\aplicacao\porta\entrada\CasoUsoGerenciarPaginas.java`: `publicar`, `despublicar`, `ordenar`.
- `modulo-evento\...\aplicacao\porta\saida\PortaRepositorioPagina.java`: `bloquearPaginasDoEvento`.
- `modulo-evento\...\aplicacao\servico\ServicoPagina.java`: implementa as operações; log `pagina_publicada eventoId=`; `ordenar` exige lista completa, sem repetição (senão 400 `ERRO_VALIDACAO`).
- `modulo-evento\...\adaptador\saida\persistencia\RepositorioPaginaJpa.java` e `AdaptadorRepositorioPagina.java`: bloqueio pessimista (`PESSIMISTIC_WRITE`) das páginas do evento durante a reordenação.
- `modulo-evento\...\adaptador\entrada\web\ControladorPagina.java`: `POST /{id}/publicacao`, `POST /{id}/despublicacao`, `PUT /ordem`.
- `modulo-evento\...\adaptador\entrada\web\dto\requisicao\RequisicaoOrdemPaginas.java` (novo).
- `modulo-aplicacao\src\test\...\application\PaginaIT.java`: novo teste `publicaDespublicaEOrdenaExigindoTodosOsIds`.

Sem migração nova; sem dependência, contrato, CORS ou cookie novos.

## Validação
- C1 `mvn -B -q clean test-compile`: OK.
- IT direcionado `-Dit.test=PaginaIT`: 6/6 verde.
- C3 `mvn -B verify`: ver resultado no commit/relatório (log de execução em `.harness\c3-s23.log`).

## Próximo passo
S24 (exclusão de rascunho; depende de S18).
