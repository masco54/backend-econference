# S32 - Limite por IP

Concluído. Validações:
- C1 (`mvn -B -q clean test-compile`): ok.
- C2 unitário `ServicoLimiteTaxaTest`: ok (novo teste de `verificarERegistrar`).
- Directed `InscricaoSiteIT` 10/10 e `LimiteInscricaoIT` 1/1 (`s32-directed.log`).
- C3 `mvn -B verify`: BUILD SUCCESS, 152 testes, 0 falhas (`c3-S32.log`, `c3-S32.exit.txt`).
- C4: app com `SPRING_PROFILES_ACTIVE=local`; saude 200; modalidades inexistente 404; POST sem CSRF 403 (`c4-S32-app.log`).

## Comportamento
- Chave `inscricao:{getRemoteAddr}`, máximo 100 por hora, janela deslizante.
- `ServicoLimiteTaxa.verificarERegistrar` faz verificação e registro atômicos (synchronized). A tentativa recusada não é registrada.
- O controlador de inscrição verifica o limite antes da validação de campos, então recusas por validação contam. Reenvios e recusas de domínio também contam.
- JSON ou UUID malformado é rejeitado pelo Jackson antes do controlador e não conta (coberto em `LimiteInscricaoIT`).
- `X-Forwarded-For` não é usado (coberto no mesmo teste).
- O 429 vem do `ManipuladorExcecoesGlobal` existente: `LIMITE_TENTATIVAS_EXCEDIDO`, `Retry-After`, e log WARN.
- Validação agora manual no controlador (mesmo formato `ERRO_VALIDACAO` com `detalhes`). O `criacao-rapida` não foi alterado.
- `LimiteInscricaoIT` usa `properties` próprio e `@DirtiesContext(AFTER_CLASS)` para que o contador em memória não vaze para outros testes.

## Arquivos alterados
- `modulo-utilitario/.../limite/ServicoLimiteTaxa.java`: `verificarERegistrar`.
- `modulo-utilitario/src/test/.../limite/ServicoLimiteTaxaTest.java`: teste atômico.
- `modulo-evento/.../web/ControladorInscricaoSite.java`: limite, validação manual, 201 via `ResponseEntity`.
- `modulo-aplicacao/src/test/.../application/LimiteInscricaoIT.java` (novo).

## Source IDs
- SPEC-RN-29 (`docs-specs/site-inscricao-evento-spec.md:109`), SPEC-DEC-12 (:227), SPEC-SEG-04 (:472), SPEC-RNF-05 (:128), SPEC-ERR-13 (:517), SPEC-RSK-01 (:585), SPEC-API-31 (:353).
- PRD-RNF-05.

## Pendências
- SPEC-RSK-01: por IP atrás de proxy, todos os usuários dividem o limite. Depende de configuração de implantação (não tratada aqui).

## Próximo passo
- S33 (consulta da inscrição por token), depende de S29.
