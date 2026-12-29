# S29 - Inscrição confirmada

## Status
Concluído. Validações: C1 ok, C2 directed `InscricaoSiteIT` 6/6 ok, C3 `mvn -B verify` BUILD SUCCESS (147 testes, 0 falhas; log `c3-S29.log`), C4 ok (package exit 0; `/api/v1/autenticacao/saude` 200; `/api/v1/site/nao-existe/modalidades` 404; POST `inscricoes` sem CSRF 403).

## Arquivos (criados)
- `modulo-evento/.../dominio/TokenInscricao.java` (semente aleatória 32 bytes; token = Base64URL(HMAC-SHA256(segredo, semente)); guarda semente e SHA-256 hex do token; token não é persistido).
- `modulo-evento/.../dominio/Inscricao.java` (@Entity `evento.inscricoes`; sem `atualizado_em` por causa do V2).
- `modulo-evento/.../aplicacao/porta/entrada/CasoUsoInscricao.java`, `aplicacao/porta/saida/PortaRepositorioInscricao.java`.
- `modulo-evento/.../aplicacao/evento/InscricaoConfirmada.java`, `aplicacao/servico/OuvinteInscricaoConfirmada.java` (AFTER_COMMIT, log só com ids).
- `modulo-evento/.../aplicacao/servico/ServicoInscricao.java`.
- `modulo-evento/.../adaptador/entrada/web/ControladorInscricaoSite.java` (`POST /api/v1/site/{endereco}/inscricoes`, 201).
- DTOs `RequisicaoInscricao`, `RespostaInscricaoCriada` (sem token).
- `adaptador/saida/persistencia/RepositorioInscricaoJpa.java`, `AdaptadorRepositorioInscricao.java`.
- `modulo-aplicacao/src/test/.../application/InscricaoSiteIT.java`.

## Arquivos (alterados)
- `PortaRepositorioModalidade` / `AdaptadorRepositorioModalidade` / `RepositorioModalidadeJpa`: `reservarVaga` (UPDATE condicional, `vagas_ocupadas < quantidade`).
- `PortaRepositorioEvento` / `AdaptadorRepositorioEvento` / `RepositorioEventoJpa`: `buscarComBloqueioCompartilhadoPorId` (PESSIMISTIC_READ, DEC-05).
- `modulo-autenticacao/.../ConfiguracaoSeguranca.java`: `permitAll` apenas para `POST /api/v1/site/*/inscricoes` (CSRF mantido).
- `application.yml`: `app.inscricao.token-segredo: ${INSCRICAO_TOKEN_SEGREDO}` (sem default), `app.privacidade.versao: ${PRIVACIDADE_VERSAO:provisoria-1}`.
- `application-local.yml`: segredo local de desenvolvimento. `application-test.yml`: valor literal de teste.

## Regras de negócio cobertas
Ordem: período -> vaga -> e-mail -> modalidade (API-31). Códigos: INSCRICOES_NAO_ABERTAS / INSCRICOES_ENCERRADAS (409), ERRO_VALIDACAO (aceite falso, 400), MODALIDADE_ESGOTADA, MODALIDADE_INDISPONIVEL, EMAIL_JA_INSCRITO (409, e-mail normalizado em minúsculas). PAGA grava valor; cobrado=false.

## Testes (InscricaoSiteIT)
1. Inscrição sem login: 201, token ausente, `token_semente`/`hash_token` gravados, vaga incrementada.
2. Aceite falso: 400.
3. E-mail repetido no mesmo evento (409), aceito em outro evento.
4. Período não aberto e encerrado: 409 com código de situação.
5. Modalidade de outro evento: MODALIDADE_INDISPONIVEL; modalidade PAGA: valor 150, cobrado false.
6. 20 threads, 1 vaga: uma 201, 19 409, `vagas_ocupadas=1`.

## Pendências / riscos
- Mapeamento "evento sem vaga" -> MODALIDADE_ESGOTADA é interpretação.
- Ordem de "sem modalidade ativa" (MODALIDADE_INDISPONIVEL antes do e-mail) é incerta.
- Rate limit (SEG-04, 429) não implementado aqui; previsto para S30/S31 se for o caso.
- S30 precisa do token para o link: deve recomputá-lo a partir de `token_semente` + `app.inscricao.token-segredo` após commit.
- App C4 precisou ser iniciado com o caminho do jar entre aspas (há espaço em "projetos econference").

## Próximo passo
S30 (e-mail de inscrição).
