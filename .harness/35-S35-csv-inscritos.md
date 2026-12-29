# S35 - CSV de inscritos

## Status
Concluído. C3 `mvn -B verify` BUILD SUCCESS (160 testes, 0 falhas; log `c3-S35.log`); C4 ok (package exit 0; `/api/v1/autenticacao/saude` 200; `GET /api/v1/eventos/{id}/inscricoes/exportacao` sem login 401).

## Arquivos (criados)
- `modulo-evento/.../adaptador/entrada/web/CsvInscritos.java`: formatação (BOM, `;`, CRLF, campos entre aspas, `'` antes de `= + - @ TAB CR`, data `dd/MM/yyyy HH:mm` em America/Sao_Paulo).

## Arquivos (alterados)
- `ControladorInscritosEvento.java`: `GET /api/v1/eventos/{eventoId}/inscricoes/exportacao` (`text/csv;charset=UTF-8`, `Content-Disposition: attachment; filename="inscritos-{enderecoSite ou eventoId}.csv"`).
- `CasoUsoInscricao.java` / `ServicoInscricao.java`: `exportarInscritos` (`exigirOrganizador`, record `Exportacao`); helper `comNomeDaModalidade` compartilhado com a listagem.
- `PortaRepositorioInscricao.java`, `AdaptadorRepositorioInscricao.java`, `RepositorioInscricaoJpa.java`: `listarTodosDoEvento` (`criadoEm` asc, desempate por id).
- CORS: `Content-Disposition` exposto ao lado de `Retry-After` em `ConfiguracaoSeguranca.java` e `modulo-utilitario/.../ConfiguracaoCors.java`.
- `InscricaoSiteIT.java`: 2 testes novos (CSV com BOM, ordem, data em São Paulo com `criado_em` fixo, `=1+1` neutralizado; CSV só com cabeçalho; convidado 200; não membro 404).

## Source IDs
- SPEC-RF-22 (`docs-specs/site-inscricao-evento-spec.md:70`), SPEC-API-34 (:356), SPEC-DEC-15 (:254), SPEC-SEG-08 (:476), SPEC-RNF-01 (:124), SPEC-TST-11 (:541), SPEC-TST-13 (:543).
- `ConfiguracaoSeguranca.java` e `ConfiguracaoCors.java` (`setExposedHeaders`).

## Não validado / pendências
- Não há teste de preflight CORS que confirme o cabeçalho `Access-Control-Expose-Headers` em runtime; a mudança é verificada só por leitura do código.
- SPEC-DEC-15 também exige que nomes de participante não tenham caracteres de controle na entrada; isso não faz parte dos critérios do S35 e não foi alterado.

## Próximo passo
S37 (nome e sobrenome na criação rápida), depende de S00; executar antes do S36.
