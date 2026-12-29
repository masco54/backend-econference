# S22 — CRUD de páginas

Status: concluído (C1, C3 e C4 verdes).

## Source IDs
- SPEC-API-21 a SPEC-API-25 (`docs-specs\site-inscricao-evento-spec.md`, linhas ~343–347)
- SPEC-RN-20 (linha ~100), SPEC-DAD-09 (linha ~299), SPEC-DEC-15 (linha ~254), ERR-10

## Arquivos criados
- `modulo-aplicacao\src\main\resources\db\migration\V4__paginas_auditoria.sql` (adiciona `criado_em` e `atualizado_em` a `evento.paginas`; V1–V3 não alteradas)
- `modulo-evento`: `dominio\SituacaoPagina`, `dominio\EnderecoPagina`, `dominio\Pagina`
- `modulo-evento`: `aplicacao\porta\saida\PortaRepositorioPagina`, `aplicacao\porta\entrada\CasoUsoGerenciarPaginas`
- `modulo-evento`: `aplicacao\servico\ServicoPagina`, `aplicacao\servico\ValidadorConteudoSite`
- `modulo-evento`: `adaptador\saida\persistencia\RepositorioPaginaJpa`, `AdaptadorRepositorioPagina`
- `modulo-evento`: `adaptador\entrada\web\ControladorPagina`, DTOs `RequisicaoPagina`, `PaginaResposta`, `PaginaResumoResposta`
- `modulo-aplicacao\src\test\...\application\PaginaIT.java` (5 testes)

## Arquivo alterado
- `ServicoNoticia`: passa a usar `ValidadorConteudoSite` (extração de regras de conteúdo e capa; comportamento inalterado, NoticiaIT 6/6 verde)

## Decisões
- Operações de página usam `exigirOrganizador` (dono ou convidado aceito), como em notícias.
- Endereço: em criação, informado ou gerado a partir do título (`sobre-nos`, `sobre-nos-2`; título sem caracteres válidos → `pagina`). Reservados: `noticias`, `inscricao`.
- `ordem` padrão = `coalesce(max(ordem), -1) + 1` por evento. Lista ordenada por `ordem` e `criado_em`.

## Validação
- C1 `mvn -B -q clean test-compile`: OK.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS (módulos: 3, 4, 45 e 131 testes, 0 falhas). Log: descartado após a execução.
- C4: `package` OK; jar subiu com perfil local; `GET /api/v1/autenticacao/saude` = 200; processo encerrado por PID.
- Correção durante validação: o teste `putSemEnderecoOrdemOuCapaMantemValoresEListaPorOrdem` criava a segunda página sem `ordem`, então ela ia para o fim. Passou a enviar `ordem: 0` explicitamente.

## Limitações conhecidas (para slices posteriores)
- Não há handler de `DataIntegrityViolation` no `ManipuladorExcecoesGlobal`. Corrida no índice único `(evento_id, endereco)` pode gerar 500.
- JSON malformado e UUID inválido ainda caem em 500 (SPEC-DEC-15 exige 400).

## Próximo passo
S23 (publicar e ordenar páginas).
