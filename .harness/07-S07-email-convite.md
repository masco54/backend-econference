# S07 — E-mail de convite

## Status
Concluído. C1, C2, C3 e C4 validados.

## Validações
- C1 `mvn -B -q clean test-compile`: OK (`07-c1.log`).
- C2 `mvn -B test`: OK (`07-c2-test.log`).
- C3 `mvn -B verify`: BUILD SUCCESS, 86 testes em modulo-aplicacao, 0 falhas (`07-c3-verify.log`).
  - Tentativas anteriores: uma falha de ambiente (fork do failsafe sem memória nativa, máquina com ~0,4 GB livres) e um IT com espaços no e-mail (400 esperado, teste corrigido).
- C4 `mvn -B -q -DskipTests package` OK; app com perfil local respondeu `/api/v1/autenticacao/saude` 200; processo encerrado.

## Arquivos
- `modulo-utilitario\...\contrato\PortaNotificacaoEmail.java` (nova porta síncrona, `enviarConviteEquipe(destinatario, tokenBruto)`).
- `modulo-autenticacao\...\adaptador\saida\email\AdaptadorNotificacaoEmail.java` (adaptador síncrono; lança `MailPreparationException` em erro de montagem; `MailException` do envio propaga; sem MDC nem log de e-mail/token).
- `modulo-autenticacao\...\adaptador\saida\email\ModelosEmail.java` (método `conviteEquipe`: link `{app.email.base-url}/convite#token=...`, valor com `HtmlUtils.htmlEscape`).
- `modulo-autenticacao\src\main\resources\templates\email\convite-equipe-email.html` (novo modelo).
- `modulo-evento\...\adaptador\saida\email\OuvinteConviteEquipeEmail.java` (`@Async` + `@TransactionalEventListener(AFTER_COMMIT)`; sucesso → `convite_enviado`; `RuntimeException` → `email_convite_falhou`; não altera o convite).
- Testes: `ModelosEmailTest` (link e escape), `AcessoEquipeEventoIT` (`@MockitoBean PortaNotificacaoEmail`; envio após commit com normalização; falha mantém convite e `enviado_em`).

## Source IDs
- PRD-ESC-01, PRD-DEP-02; SPEC-RF-01, SPEC-DEC-01, 08, 11, SPEC-SEG-06, 11, SPEC-ERR-14, §12 (plano S07).

## Próximo passo
S08 (reenviar e revogar; depende de S07).
