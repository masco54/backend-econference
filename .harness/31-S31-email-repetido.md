# S31 - E-mail repetido

Concluído. Validações:
- C1 (compilação via `verify`): ok.
- Directed `InscricaoSiteIT`: 10/10 ok (log `s31-directed.log`).
- C3 `mvn -B verify`: BUILD SUCCESS, 151 testes, 0 falhas (log `c3-S31.log`).
- C4: package ok; app com `SPRING_PROFILES_ACTIVE=local`; saude 200; modalidades inexistente 404; POST sem CSRF 403.

## Comportamento
- E-mail já inscrito (qualquer caixa, pois o e-mail é normalizado): o serviço republica `InscricaoConfirmada` da inscrição existente, sem gravar nada, e o controlador responde `409 EMAIL_JA_INSCRITO` depois do commit. O ouvinte AFTER_COMMIT reenvia o mesmo link (token recalculado da semente).
- Ordem mantida: período, vaga no evento (`MODALIDADE_ESGOTADA` sem reenvio), e-mail, depois modalidade.
- Corrida na última vaga (`reservarVaga` falha): se o e-mail já existe, reenvia e responde já inscrito; senão, esgotada.

## Arquivos alterados
- `modulo-evento/.../aplicacao/servico/ServicoInscricao.java`: `buscarPorEmailNoEvento`, `reenviarLinkExistente`, `Resultado(..., jaInscrito)`.
- `modulo-evento/.../aplicacao/porta/entrada/CasoUsoInscricao.java`: `Resultado` com `jaInscrito`.
- `modulo-evento/.../aplicacao/porta/saida/PortaRepositorioInscricao.java`: `existeEmailNoEvento` substituído por `buscarPorEmailNoEvento`.
- `modulo-evento/.../adaptador/saida/persistencia/AdaptadorRepositorioInscricao.java` e `RepositorioInscricaoJpa.java`: `findByEventoIdAndEmail`.
- `modulo-evento/.../adaptador/entrada/web/ControladorInscricaoSite.java`: 409 `EMAIL_JA_INSCRITO` quando `jaInscrito`.
- `modulo-aplicacao/src/test/.../InscricaoSiteIT.java`: 2 testes novos (repetição em outra caixa reenvia o mesmo link sem nova linha; repetição com vagas esgotadas responde esgotada sem reenvio).

## Limitações
- Corrida com violação de `UNIQUE (evento_id, email)` no INSERT: responde `EMAIL_JA_INSCRITO`, mas não reenvia, porque a transação sofre rollback.
- Mensagem de `EMAIL_JA_INSCRITO` do controlador usa escapes unicode. A mensagem do serviço ainda tem a codificação antiga (pré-existente, não tocada).

## Source IDs
- SPEC-RF-18, SPEC-RN-24, SPEC-API-31 (ordem dos 409), SPEC-ERR-12, SPEC-SEG-12, SPEC-TST-09.

## Próximo passo
- S32 (limite por IP, 100/h). Depende de S31, já concluído.
