# S28 - Prévia para organizadores (SPEC-API-44 a SPEC-API-48)

## Arquivos alterados
- modulo-evento: `aplicacao/porta/entrada/CasoUsoPreviaEvento.java` (novo): `consultar`, `listarNoticias`, `obterNoticia`, `obterPagina`, `listarModalidades`, todos por `UUID eventoId`.
- modulo-evento: `aplicacao/servico/ServicoPreviaEvento.java` (novo): `ServicoAcessoEvento.exigirOrganizador` em todos os métodos; só conteúdo PUBLICADA; situação de inscrição via `SituacaoInscricaoSite.calcular` com `Clock`.
- modulo-evento: `adaptador/entrada/web/ControladorPreviaEvento.java` (novo): `/api/v1/eventos/{eventoId}/previa` com GET raiz, `/noticias`, `/noticias/{noticiaId}`, `/paginas/{paginaEndereco}`, `/modalidades`. Reusa `MapeadorSitePublico` e `MapeadorConteudoSitePublico`.
- modulo-aplicacao: `SitePublicoIT` (+1 teste `previaSoEhVistaPelOrganizadorEMostraSoConteudoPublicadoEmQualquerStatus`, +helper `criarModalidade` reaproveitado).

## Regra
- Prévia exige organizador (ou membro com convite ACEITO); outros recebem 404.
- `enderecoSite` retorna nulo na prévia (site ainda não publicado é permitido).
- Conteúdo de rascunho não aparece na prévia (paginas, noticias, modalidades filtradas como na pública; rascunho por endereço → 404).

## Premissa assumida
- Membro de equipe (convite ACEITO) é tratado como organizador na prévia, conforme `ServicoAcessoEvento.exigirOrganizador` e SPEC-SEG-02. Não é ponto confirmado pela SPEC.

## Validação
- C1 `mvn -B -q clean test-compile`: exit 0.
- Directed `SitePublicoIT`: 7/7 verde (`.harness\28-directed-sitepublico.log`).
- C3 `mvn -B verify`: 141 testes, 0 falhas, BUILD SUCCESS (`.harness\c3-S28.log`).
- C4: `package` exit 0; `/api/v1/autenticacao/saude` 200; `/api/v1/site/nao-existe/modalidades` 404; `/api/v1/eventos/{id}/previa` sem login 401; processo parado.
- Commit: `efbe0e8`.

## Source IDs
- SPEC-API-44 a SPEC-API-48 (`docs-specs\site-inscricao-evento-spec.md` linhas 366–370), SPEC-SEG-02 (linha 470), SPEC-QA-12 (linha 614).

## Não validado / pendências
- Nenhuma.

## Próximo passo
- S29 (inscrição confirmada) segundo o plano, linha ~521.
