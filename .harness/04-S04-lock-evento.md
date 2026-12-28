# S04 - Lock em mutações de evento (SPEC-DEC-06, SPEC-TST-14, PRD-RNF-04)

## Alterado
- `modulo-evento`: `PortaRepositorioEvento.buscarPorIdComBloqueio`, `AdaptadorRepositorioEvento`, `RepositorioEventoJpa.buscarComBloqueioPorId` (`PESSIMISTIC_WRITE`).
- `ServicoAcessoEvento`: `exigirOrganizadorComBloqueio` e `exigirPrincipalComBloqueio`.
- Mutações usam a leitura bloqueada: `ServicoEvento.atualizarConfiguracaoBasica`, `ServicoModalidade.criar/atualizar`, `ServicoLogoEvento.enviarLogo`, `ServicoChecklistPublicacao.publicar`, `ServicoEncerramentoEvento.encerrar`.
- Testes: `ServicoChecklistPublicacaoTest` stuba `buscarPorId` (consulta) e `buscarPorIdComBloqueio` (publicação).
- Novo: `modulo-aplicacao/src/test/.../EventoConcorrenciaIT.java` (SPEC-TST-14, PostgreSQL via perfil test). Trava o evento com `SELECT ... FOR UPDATE` em outra conexão, grava ENCERRADO, dispara PUT em thread separada, verifica que a escrita espera e, após commit, responde 409 sem reverter o nome.

## Validação
- C1 `mvn -B -q clean test-compile`: OK.
- C2 `mvn -B test`: BUILD SUCCESS (10 testes evento, demais módulos OK).
- C3 `mvn -B verify`: BUILD SUCCESS, 76 ITs, 0 falhas (log `.harness\04-c3-verify.log`).
- C4 `package` OK; perfil local com health `/api/v1/autenticacao/saude` = 200 (log `.harness\04-c4-app.*.log`); processo parado pelo PID.
- Ressalva: o teste de concorrência não foi executado contra a versão sem lock para provar que falha sem o fix; a asserção de "espera" depende do bloqueio.

## Source IDs
- SPEC-DEC-06, SPEC-TST-14, PRD-RNF-04; plano `docs-specs\implementation-slices.md` linhas 198-209.

## Próximo passo
- S05 (`docs-specs\implementation-slices.md` linha 211).
