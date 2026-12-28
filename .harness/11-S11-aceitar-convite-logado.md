# S11 - Aceitar convite logado (POST /api/v1/convites/aceite)

## Arquivos alterados
- modulo-evento: ServicoConvitesOrganizador (aceitarLogado), CasoUsoConvitesOrganizador (aceitarLogado, ResultadoAceite), ControladorConvitesOrganizador (rota /aceite, RespostaAceiteConvite), dto/requisicao/RequisicaoAceiteConvite (novo)
- modulo-aplicacao: AcessoEquipeEventoIT (4 testes S11)

## Comportamento
- Autenticado + CSRF. Token hasheado SHA-256 e comparado com o convite.
- 200 {eventoId, nomeEvento}; 400 CONVITE_INVALIDO (revogado/expirado/evento encerrado); 403 CONVITE_OUTRO_EMAIL (convite continua PENDENTE); 409 CONVITE_JA_ACEITO.
- Comparacao de e-mail case-insensitive. Auditoria ACEITO.

## Validacao
- C1 mvn -B -q clean test-compile: OK
- C2 mvn -B test: OK
- C3 mvn -B verify "-DargLine=-Xmx1024m -Xss512k": BUILD SUCCESS, 103 testes (log .harness\11-c3-verify-3.log)
- C4 package + jar local: /api/v1/autenticacao/saude = 200; jar parado por PID.

## Problemas resolvidos
- Erro de compilacao (token indefinido) na edicao do teste encerrado: restaurado tokenEnviado/convidar/entrarComoParticipante.
- E-mail de teste compartilhado com S10 causava interferencia (DB sem rollback); e-mail unico.

## Source IDs
- SPEC-API-07, RN-02/06/07, ERR-03/05, DEC-06, TST-14 (docs-specs\site-inscricao-evento-spec.md)

## Proximo passo
- S12 (plano docs-specs\implementation-slices.md, linha ~305).
