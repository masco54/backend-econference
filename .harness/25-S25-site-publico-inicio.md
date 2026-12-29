# S25 — Site público: início

## Status
Concluído e validado (C1, directed IT, C3, C4).

## Arquivos criados/alterados
- modulo-evento: `dominio/SituacaoInscricaoSite.java`, `dominio/SitePublico.java`
- modulo-evento: `aplicacao/porta/entrada/CasoUsoSitePublico.java`, `aplicacao/servico/ServicoSitePublico.java`
- modulo-evento: `adaptador/entrada/web/ControladorSitePublico.java`
- modulo-evento: `adaptador/entrada/web/dto/resposta/SitePublicoResposta.java`
- modulo-evento: `adaptador/entrada/web/dto/mapeador/MapeadorSitePublico.java`; `MapeadorEvento.urlLogo` virou público
- modulo-autenticacao: `configuracao/ConfiguracaoSeguranca.java` — `GET /api/v1/site/**` permitAll
- modulo-aplicacao (teste): `SitePublicoIT.java` (3 testes)

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: exit 0
- Directed `SitePublicoIT`: 3/3 verde, BUILD SUCCESS
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: 137 testes, 0 falhas, BUILD SUCCESS (log em `.harness\c3-s25.log`)
- C4: package OK; app subiu com perfil local; `GET /api/v1/autenticacao/saude` = 200; `GET /api/v1/site/inexistente` = 404; processo parado

## Source IDs
- SPEC API-30 (`docs-specs\site-inscricao-evento-spec.md:352`), §8.3 (`:385`)
- PRD: escopo do site público

## Não validado
- Nada pendente para S25.

## Próximo passo
S26 (notícias e páginas públicas), depende de S21 e S25.
