# S26 — Notícias e páginas públicas

## Status
Concluído e validado (C1, directed IT, C3, C4).

## Arquivos criados/alterados
- modulo-evento porta: `PortaRepositorioNoticia.listarPublicadasDoEvento`, `PortaRepositorioPagina.buscarPublicadaPorEndereco`
- modulo-evento persistência: `AdaptadorRepositorioNoticia`, `RepositorioNoticiaJpa.findByEventoIdAndSituacao`, `AdaptadorRepositorioPagina`, `RepositorioPaginaJpa.findByEventoIdAndEnderecoAndSituacao`
- modulo-evento aplicação: `porta/entrada/CasoUsoConteudoSitePublico.java`, `servico/ServicoConteudoSitePublico.java`
- modulo-evento web: `ControladorSitePublico` (3 rotas novas), `dto/resposta/ConteudoSitePublicoResposta.java`, `dto/mapeador/MapeadorConteudoSitePublico.java`
- modulo-aplicacao (teste): 2 casos novos em `SitePublicoIT` (total 5)

## Rotas
- `GET /api/v1/site/{endereco}/noticias` (paginada, `publicadaEm` desc, só PUBLICADA)
- `GET /api/v1/site/{endereco}/noticias/{noticiaId}` (404 se rascunho/outro site)
- `GET /api/v1/site/{endereco}/paginas/{paginaEndereco}` (404 se rascunho/outro site)

## Comandos e resultados
- C1: exit 0
- Directed `SitePublicoIT`: 5/5 verde
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: 139 testes, 0 falhas, BUILD SUCCESS (`.harness\c3-s26.log`)
- C4: jar subiu; `/api/v1/autenticacao/saude` = 200; `/api/v1/site/inexistente/noticias` = 404; processo parado

## Source IDs
- SPEC API-40 a 42 (`docs-specs\site-inscricao-evento-spec.md:356-358`)
- PRD-ESC-07, 08

## Não validado
- Nada pendente para S26.

## Próximo passo
S27 (modalidades públicas), depende de S14 e S25.
