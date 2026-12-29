# S27 - Modalidades públicas (SPEC-API-43, SPEC-RF-16)

## Arquivos alterados
- modulo-evento: `PortaRepositorioModalidade` (+`listarAtivasDoEvento`), `AdaptadorRepositorioModalidade`, `RepositorioModalidadeJpa` (+`findByEventoIdAndAtivaTrueOrderByOrdemAscCriadoEmAsc`).
- modulo-evento: `CasoUsoConteudoSitePublico` (+`listarModalidades`), `ServicoConteudoSitePublico` (+`PortaRepositorioModalidade`, resolve o evento publicado).
- modulo-evento: `ConteudoSitePublicoResposta` (+`DisponibilidadeModalidade` DISPONIVEL/ESGOTADA, +`ModalidadePublicaResposta`), `MapeadorConteudoSitePublico` (+`paraModalidades`), `ControladorSitePublico` (+`GET /api/v1/site/{endereco}/modalidades`).
- modulo-aplicacao: `SitePublicoIT` (+1 teste `modalidadesAtivasSaoListadasPorOrdemComDisponibilidadeSemLogin`, +helper `criarModalidade`).

## Regra
- Lista só `ativa = true`, ordenada por `ordem` e depois `criadoEm`.
- `DISPONIVEL` quando `vagasOcupadas < quantidade`; caso contrário `ESGOTADA` (SPEC-QA-12).
- Site sem publicação ou rascunho: 404 (SPEC-API-43).
- Preço só aparece para PAGA (campo nulo na gratuita).

## Validação
- C1 `mvn -B -q clean test-compile`: exit 0 (após corrigir import ausente em `ServicoConteudoSitePublico`).
- Directed `SitePublicoIT`: 6/6 verde (`.harness\27-directed-sitepublico.log`).
- C3 `mvn -B verify`: 140 testes, 0 falhas, BUILD SUCCESS (`.harness\c3-S27.log`).
- C4: `mvn -B -q -DskipTests package` exit 0; app perfil local: `/api/v1/autenticacao/saude` 200; `/api/v1/site/nao-existe/modalidades` 404; processo parado (PID 8884).

## Source IDs
- SPEC-API-43 (`docs-specs\site-inscricao-evento-spec.md` linha 365), SPEC-RF-16 (linha 64), SPEC-QA-12 (linha 614).

## Não validado / pendências
- Nenhuma além de C4 (ver acima).

## Próximo passo
- S28 segundo o plano.
