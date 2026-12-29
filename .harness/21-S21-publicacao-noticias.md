# S21 — Publicar e despublicar notícias

## Status
Concluído. C1, C3 e C4 verdes.

## Arquivos alterados
- modulo-evento/.../dominio/Noticia.java: `publicar(Instant)` grava `publicadaEm` só na primeira publicação; `despublicar()` volta a RASCUNHO e mantém `publicadaEm`.
- modulo-evento/.../aplicacao/porta/entrada/CasoUsoGerenciarNoticias.java: `publicar`, `despublicar`.
- modulo-evento/.../aplicacao/servico/ServicoNoticia.java: `Clock relogio`; publicar é idempotente e registra `noticia_publicada eventoId=...` só na transição; despublicar é idempotente. Ambos funcionam em evento ENCERRADO (SPEC-RN-19).
- modulo-evento/.../adaptador/entrada/web/ControladorNoticia.java: `POST .../noticias/{noticiaId}/publicacao` (200 Noticia) e `POST .../noticias/{noticiaId}/despublicacao` (200 Noticia).
- modulo-aplicacao/src/test/.../application/NoticiaIT.java: novo caso `publicarEDespublicarSaoIdempotentesEMantemPrimeiraPublicacao`.
- Correção do S20: as operações de notícia passaram de `exigirPrincipal` para `exigirOrganizador` (ver handoff S20).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: verde.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 126 ITs, 0 falhas (após corrigir o teste).
- C4 `package` + `java -jar ... --spring.profiles.active=local`: `GET /api/v1/autenticacao/saude` = 200; processo parado pelo PID.

## Correções durante a validação
- Teste `publicarEDespublicarSao...`: comparava string com 9 casas decimais com a resposta do banco (6 casas). Passou a comparar `Instant`.
- `ServicoNoticia.publicar` trunca o instante para microssegundos (precisão do banco), para que a primeira resposta e as seguintes sejam iguais.

## Source IDs
- SPEC-API-19 (site-inscricao-evento-spec.md:341), SPEC-API-20 (:342), SPEC-RN-19 (:99), SPEC-TST-07 (:537), SPEC-RN-01 (:81).
- PRD-ESC-08, PRD-MET-01 (log `noticia_publicada`).

## Decisões
- Publicar e despublicar usam `exigirOrganizador`, porque a tabela de API diz "REST Organizador" e SPEC-RN-01 dá ao convidado a configuração de notícias. Esse é o mesmo critério das operações do S20.
- Log `noticia_publicada` é emitido só na transição RASCUNHO→PUBLICADA. Repetições não geram log.
- Sem coluna nova. Sem migração.

## Próximo passo
S22 (CRUD de páginas, docs-specs\implementation-slices.md:447).
