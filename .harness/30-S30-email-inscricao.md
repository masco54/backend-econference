# S30 - E-mail de inscrição confirmada

Concluído. Validações:
- C1 `mvn -B -q clean test-compile`: ok.
- Directed `InscricaoSiteIT`: 8/8 ok (log `s30-directed.log`).
- C3 `mvn -B verify`: BUILD SUCCESS, 149 testes, 0 falhas (log `c3-S30.log`).
- C4: package ok; app iniciado com `SPRING_PROFILES_ACTIVE=local`; `/api/v1/autenticacao/saude` 200; `/api/v1/site/nao-existe/modalidades` 404; POST inscrições sem CSRF 403.

## Arquivos alterados
- `modulo-evento/.../dominio/TokenInscricao.java`: `tokenDe(segredo, semente)`.
- `modulo-evento/.../dominio/Inscricao.java`: campo `emailEnviadoEm` (`email_enviado_em`).
- `modulo-evento/.../aplicacao/porta/saida/PortaRepositorioInscricao.java`: `registrarEnvioEmail`.
- `modulo-evento/.../adaptador/saida/persistencia/RepositorioInscricaoJpa.java` e `AdaptadorRepositorioInscricao.java`: UPDATE de `email_enviado_em`.
- `modulo-evento/.../aplicacao/evento/InscricaoConfirmada.java` e `aplicacao/servico/ServicoInscricao.java`: evento carrega dados do e-mail.
- `modulo-evento/.../adaptador/saida/email/OuvinteInscricaoEmail.java` (novo): `@Async` + `AFTER_COMMIT`; log só com ids e classe da exceção.
- `modulo-utilitario/.../contrato/PortaNotificacaoEmail.java` e `DadosInscricaoEmail.java` (novo).
- `modulo-autenticacao/.../adaptador/saida/email/AdaptadorNotificacaoEmail.java` e `ModelosEmail.java`.
- `modulo-autenticacao/src/main/resources/templates/email/inscricao-confirmada-email.html` (novo).
- `modulo-aplicacao/src/test/.../application/InscricaoSiteIT.java`: `@MockitoBean` e 2 testes (envio com token e marca de envio; falha de envio mantém inscrição).

## Source IDs
- SPEC-DEC-04 (token), SPEC-DEC-08 (e-mail após commit, async), SPEC-DEC-11 (link `#token=`), SPEC-RN-27 / ERR-14 (falha não derruba inscrição), SEG-11 (logs sem dados pessoais), SPEC-RNF-01 (horário São Paulo).

## Pendências conhecidas
- Limite de POST (SEG-04/DEC-12, 100/h) não implementado; previsto para S30/S31 no plano.

## Próximo passo
- S31 (e-mail repetido, 409 EMAIL_JA_INSCRITO com reenvio do mesmo link).
