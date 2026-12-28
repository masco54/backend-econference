# S09 (consultar convite) e S10 (ativar conta pelo convite)

Status: concluídos e validados. Commit único combinado (S09 e S10 foram escritos juntos; não foram separados em dois commits).

## Arquivos
- Novos: `modulo-utilitario\...\contrato\PortaContaConvidado.java`, `modulo-autenticacao\...\adaptador\saida\identidade\AdaptadorContaConvidado.java`, `modulo-evento\...\aplicacao\porta\entrada\CasoUsoConvitesOrganizador.java`, `modulo-evento\...\aplicacao\servico\ServicoConvitesOrganizador.java`, `modulo-evento\...\adaptador\entrada\web\ControladorConvitesOrganizador.java`, DTOs `RequisicaoConsultaConvite.java` e `RequisicaoAtivacaoConvite.java`.
- Alterados: `RepositorioUsuarioJpa` (`existsByEmailIgnoreCase`), `RepositorioConviteOrganizadorJpa` (`findByHashToken`), `PortaRepositorioConviteOrganizador` e `AdaptadorRepositorioConviteOrganizador` (`buscarPorHashToken`), `ConviteOrganizador` (`aceitar`), `ConfiguracaoSeguranca` (POST permitAll em `/api/v1/convites/consulta` e `/ativacao`), `AcessoEquipeEventoIT` (novos testes e helpers).

## Contratos
- `POST /api/v1/convites/consulta` `{token}` -> 200 `{nomeEvento, email, situacao, expiraEm, possuiConta}`; estado inválido -> 400 `CONVITE_INVALIDO`.
- `POST /api/v1/convites/ativacao` `{token, primeiroNome, sobrenome, senha}` -> 201 `{eventoId, usuario}` + cookie de sessão; ACEITO -> 409 `CONVITE_JA_ACEITO`; e-mail existente (case-insensitive) -> 409 `EMAIL_JA_CADASTRADO`; validação -> 400 `ERRO_VALIDACAO`.

## Validações
- C1 `mvn -B -q clean test-compile`: exit 0. Log `09-c1-compile.log`.
- C2 `mvn -B test`: BUILD SUCCESS. Log `09-c2-test.log`.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 99 testes de integração (AcessoEquipeEventoIT com 27). Log `09-c3-verify-retry3.log`.
  - Tentativas anteriores falharam por crash do fork do failsafe (memória; ver `09-c3-verify.log`, `09-c3-verify-retry*.log`). O limite de heap no fork via `-DargLine` resolveu. Não é alteração de código.
- C4: `package` exit 0; jar local em `:8080`; `GET /api/v1/autenticacao/saude` 200; `POST /api/v1/convites/consulta` sem token CSRF -> 403 (esperado, coberto pelo teste). Jar parado. Logs `09-c4-run.log`, `09-c4-run-err.log`.

## Source IDs
- SPEC API-05 e API-06, RN-06/07, ERR-03/05, SEG-01/03, DEC-03/06, RSK-04/05.

## Não validado / pendências
- E-mails antigos em fluxos legados (SPEC-RSK-04/05): novos fluxos comparam em minúsculas.

## Próximo passo
- S11 (aceitar convite logado), conforme o plano §3.
