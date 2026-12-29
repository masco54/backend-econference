# S20 — CRUD de notícias

## Status
Concluído. C1, C2 (coberto pela fase test do C3), C3 e C4 verdes.

## Arquivos alterados
- modulo-aplicacao/src/main/resources/db/migration/V3__noticias_auditoria.sql (novo): `ALTER TABLE evento.noticias ADD COLUMN criado_em ... NOT NULL DEFAULT CURRENT_TIMESTAMP` e `atualizado_em`. V1 e V2 não foram editadas.
- modulo-evento/.../dominio/Noticia.java (novo, estende `EntidadeBase`): `criar(...)` sempre em RASCUNHO; `atualizar(titulo, conteudo, capaImagemId)` com capa nula mantendo a atual.
- modulo-evento/.../dominio/SituacaoNoticia.java (novo): RASCUNHO, PUBLICADA.
- modulo-evento/.../dominio/PaginaNoticias.java (novo, record).
- modulo-evento/.../aplicacao/porta/entrada/CasoUsoGerenciarNoticias.java (novo): listar, obter, criar, atualizar, excluir; `ComandoNoticia`.
- modulo-evento/.../aplicacao/porta/saida/PortaRepositorioNoticia.java (novo).
- modulo-evento/.../aplicacao/servico/ServicoNoticia.java (novo): sanitização, limite de 100.000 após sanitizar, vazio após sanitizar, capa do próprio evento.
- modulo-evento/.../aplicacao/porta/saida/PortaRepositorioImagemSite.java e adaptador: novo método `existeDoEvento(imagemId, eventoId)` (`RepositorioImagemSiteJpa.existsByIdAndEventoId`).
- modulo-evento/.../adaptador/saida/persistencia/RepositorioNoticiaJpa.java e AdaptadorRepositorioNoticia.java (novos): buscas sempre com `evento_id`; listagem por `criadoEm` desc.
- modulo-evento/.../adaptador/entrada/web/ControladorNoticia.java (novo): `/api/v1/eventos/{eventoId}/noticias` (GET lista, POST 201, GET id, PUT id, DELETE 204).
- DTOs novos: RequisicaoNoticia, NoticiaResumoResposta, NoticiaResposta, PaginaNoticiasResposta.
- modulo-aplicacao/src/test/.../application/NoticiaIT.java (novo, 5 casos).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: compilou após renomear um helper que sombreava `put` do MockMvc.
- IT dirigido `mvn -B verify -Dit.test=NoticiaIT -Dtest=NoticiaIT ...`: 5 testes, 0 falhas.
- C2 `mvn -B test`: 45 testes de unidade do módulo evento e demais módulos, 0 falhas (executado dentro da fase test do C3).
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS. Failsafe: 125 ITs, 0 falhas, incluindo NoticiaIT (5) e MigracaoV2IT (4). O exit code 1 da sessão veio de avisos no stderr, não de falha do Maven.
- C4: jar empacotado, `--spring.profiles.active=local`, `GET /api/v1/autenticacao/saude` = 200, processo parado.

## Source IDs
- SPEC-RF-12 (site-inscricao-evento-spec.md:60), SPEC-RN-19 (:99), SPEC-RN-01 (:81), SPEC-API-14 a 18 (:336-340), SPEC-DAD-08 (:298), SPEC-SEG-02 (:470), SPEC-SEG-06 (:474), SPEC-RNF-07 (:130), §8.3 `NoticiaResumo`/`Noticia` (:382-383). PRD-ESC-08, PRD-ESC-19, PRD-RNF-09.

## Decisões e pendências
- Correção (S21): S20 usava `exigirPrincipal` (só o dono). SPEC-RN-01 e a tabela de API dizem Organizador (dono ou convidado ACEITO), e o convidado configura notícias. Corrigido para `exigirOrganizador` em todas as operações. Não membros continuam recebendo 404.
- V3 adiciona `criado_em` e `atualizado_em` a `evento.noticias`. A SPEC-DAD-08 não os lista, mas SPEC-DAD-07 e a regra de auditoria exigem. V2 já aplicada não foi alterada.
- Leitura e escrita usam `exigirOrganizador` (dono ou convidado ACEITO), conforme SPEC-RN-01 e a tabela de API. (A versão original usava `exigirPrincipal` por engano; corrigida no S21.)
- Pendente de S18: o upload de imagem ainda exige organizador. Com a escolha acima, convidado pode usar capa de imagem enviada pelo organizador, mas não enviar imagem.
- Limite de conteúdo medido com `String.length()` sobre o HTML já sanitizado. É conservador em relação ao `VARCHAR(100000)`.
- Vazio após sanitizar: sem texto (tags removidas) e sem `<img>`.

## Próximo passo
S21 (ver docs-specs\implementation-slices.md:437).
Commit: ver `git log` (feat: CRUD de notícias S20).
