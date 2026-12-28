# S05 - "Meus Eventos" do convidado

## Status
Concluído e validado (C1, C2, C3, C4).

## Arquivos alterados
- `modulo-evento/.../dominio/PapelNoEvento.java` (novo): enum PRINCIPAL, CONVIDADO.
- `modulo-evento/.../dominio/ItemMeusEventos.java` (novo): record evento + papel.
- `modulo-evento/.../dominio/PaginaMeusEventos.java` (novo): record itens, pagina, tamanho, totalItens, totalPaginas.
- `CasoUsoConsultarEventos.java`: `listarMeusEventos` retorna `PaginaMeusEventos`.
- `PortaRepositorioEvento.java` / `RepositorioEventoJpa.java` / `AdaptadorRepositorioEvento.java`: `listarDoUsuario` (organizador próprio + convite ACEITO, sem duplicar, ordenado por criadoEm desc).
- `ServicoEvento.java`: `listarMeusEventos` usa `listarDoUsuario` e calcula papel (PRINCIPAL se organizador_id = usuário, senão CONVIDADO).
- `MapeadorEvento.java`: `paraPaginaMeusEventosResposta`; `EventoResposta` recebe `temaSite` = "PADRAO".
- `EventoResumoResposta.java`: novos campos `enderecoSite` (null) e `papelNoEvento`.
- `EventoResposta.java`: novo campo `temaSite`.
- `ControladorEvento.java`: `listarMeusEventos` usa o novo mapeador.
- `modulo-aplicacao/.../AcessoEquipeEventoIT.java`: teste `meusEventos_incluiConviteAceitoComoConvidado_eOcultaPendenteERevogado`.

## Decisões
- `enderecoSite` fica `null` até o S15 (campo anulável no SPEC; SPEC-API-44 admite null). Não é divergência de bloqueio.
- Demais respostas `EventoResposta` (SPEC-API-37) com `enderecoSite`/`papelNoEvento` ficam pendentes para os slices que as tocam; o S05 cobre apenas os itens da listagem e `temaSite` no `EventoResposta`.

## Validação
- C1 `mvn -B -q clean test-compile`: OK.
- C2 `mvn -B test`: BUILD SUCCESS (log `.harness\05-c2-test.log`).
- C3 `mvn -B verify`: BUILD SUCCESS, 77 ITs, 0 falhas (log `.harness\05-c3-verify.log`).
- C4 package + perfil local: health `/api/v1/autenticacao/saude` 200 (logs `.harness\05-c4-app.*.log`); processo encerrado.

## Não validado
- Nada pendente no escopo do S05.

## Source IDs
- PRD-JRN-01; SPEC-RF-04, SPEC-RN-02, SPEC-RN-22, SPEC-API-36, SPEC-API-37, SPEC-DAD-01, SPEC-DAD-04, §8.3.

## Próximo passo
- S06 (depende de S02 e S04, ambos concluídos).
