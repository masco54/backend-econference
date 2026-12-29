# S18 — Imagens do site

## Status
Concluído (C1, C2, C3 e C4 validados).

## Arquivos alterados
- modulo-utilitario/.../excecao/ManipuladorExcecoesGlobal.java: `MaxUploadSizeExceededException` escolhe `IMAGEM_TAMANHO_EXCEDIDO` quando a URI contém `/imagens`; senão `LOGO_TAMANHO_EXCEDIDO`. Status 413 mantido.
- modulo-autenticacao/.../configuracao/ConfiguracaoSeguranca.java: `GET /api/v1/imagens/*` público (SPEC-SEG-01).
- modulo-aplicacao/src/main/resources/application.yml: `app.site.imagens.diretorio` (`SITE_IMAGENS_DIRETORIO`, default `./armazenamento/imagens`).
- Novos em modulo-evento: `dominio/FormatoImagem.java` (PNG/JPEG/WEBP por magic bytes), `dominio/ImagemSite.java` (entidade `evento.imagens_site`), `aplicacao/porta/entrada/CasoUsoEnviarImagemSite.java`, `CasoUsoObterImagemSite.java`, `aplicacao/porta/saida/PortaRepositorioImagemSite.java`, `aplicacao/servico/ServicoArmazenamentoImagem.java`, `aplicacao/servico/ServicoImagemSite.java`, `adaptador/saida/persistencia/AdaptadorRepositorioImagemSite.java`, `RepositorioImagemSiteJpa.java`, `adaptador/entrada/web/ControladorImagemSite.java`, `dto/resposta/ImagemSiteResposta.java`.
- Teste novo: modulo-aplicacao/src/test/.../application/ImagemSiteIT.java (5 casos).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: EXIT=0.
- C2 `mvn -B test`: BUILD SUCCESS, 40 testes.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 120 ITs, 0 falhas (ImagemSiteIT 5/5).
- C4: jar com perfil local, `GET /api/v1/autenticacao/saude` = 200, PID 7048 parado.

## Source IDs
- SPEC-RF-14 (site-inscricao-evento-spec.md:62), SPEC-DEC-10 (:211), SPEC-DAD-10 (:300), SPEC-API-29 (:351), SPEC-SEG-01 (:469), SPEC-ERR-16 (:520).

## Decisões e pendências
- Upload em evento publicado é permitido (sem `verificarEditavel`), conforme SPEC-DEC-10. Premissa.
- Limite de 10MB verificado no controlador; detecção por URI no handler global.

## Próximo passo
S19 (ver docs-specs\implementation-slices.md:402).
