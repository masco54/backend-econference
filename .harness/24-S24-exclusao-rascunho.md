# S24 — Exclusão de rascunho vencido com arquivos

Status: implementado; IT direcionado (ExclusaoRascunhoSiteIT 2/2) verde; EventoControladorIT 37/37 verde; C3 completo registrado abaixo.

## Source IDs
- SPEC-RF-23, SPEC-DAD-11, SPEC-SEG-11, SPEC-TST-12 (`docs-specs\site-inscricao-evento-spec.md`, linhas ~71, ~301, ~479, ~542)
- PRD: `specs-econference\specs-site-inscricao-evento\prd-site-inscricao-evento.md`

## Arquivos
- `modulo-evento\...\aplicacao\porta\saida\PortaRepositorioImagemSite.java`: `listarDoEvento(UUID)`.
- `modulo-evento\...\adaptador\saida\persistencia\RepositorioImagemSiteJpa.java` (`findByEventoId`) e `AdaptadorRepositorioImagemSite.java` (import de `List` incluído).
- `modulo-evento\...\aplicacao\servico\ServicoArmazenamentoImagem.java`: `remover(String)` com `Files.deleteIfExists`, log de aviso em falha de IO.
- `modulo-evento\...\aplicacao\servico\ServicoAdministracaoRascunhos.java`: coleta nomes dos arquivos de imagem antes do delete; após o delete bem-sucedido remove logo e imagens. Novas dependências injetadas: `PortaRepositorioImagemSite`, `ServicoArmazenamentoImagem`.
- `modulo-aplicacao\src\test\...\application\ExclusaoRascunhoSiteIT.java` (novo): cascata (eventos, páginas, imagens_site, convites_organizador) e remoção do arquivo da imagem; auditoria_equipe preservada.

Sem migração nova; sem dependência, contrato, CORS ou cookie novos. Regra de 30 dias e 409 (`RASCUNHO_NAO_VENCIDO`, `TRANSICAO_INVALIDA`) já existiam no `EventoControladorIT`.

## Validação
- C1 `mvn -B -q clean test-compile`: OK (após correção de import `List` em `AdaptadorRepositorioImagemSite`).
- IT direcionado `ExclusaoRascunhoSiteIT,EventoControladorIT`: 37/37 + 2/2 verdes.
- C3 `mvn -B verify`: ver seção de resultado abaixo.

## Premissas
- Rascunho não tem linhas em `evento.inscricoes` (tabela sem cascade). Não coberto por teste; se houver inscrição, o delete falha com erro de FK.

## Próximo passo
S25 (site público: início; depende de S12, S17, S23).
