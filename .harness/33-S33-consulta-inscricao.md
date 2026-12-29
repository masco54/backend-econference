# S33 - Consulta da inscrição

## Status
Concluído. C1 ok; C3 `mvn -B verify` BUILD SUCCESS (156 testes, 0 falhas; log `c3-S33.log`); C4 ok (package exit 0; `/api/v1/autenticacao/saude` 200; `POST /api/v1/inscricoes/consulta` sem CSRF 403).

## Arquivos (criados)
- `modulo-evento/.../adaptador/entrada/web/ControladorConsultaInscricao.java` (`POST /api/v1/inscricoes/consulta`).
- `modulo-evento/.../adaptador/entrada/web/dto/requisicao/RequisicaoConsultaInscricao.java` (`token` no corpo, `@NotBlank`, `@Size(max=100)`).
- `modulo-evento/.../adaptador/entrada/web/dto/resposta/RespostaInscricaoDetalhe.java` (InscricaoDetalhe: campos de `RespostaInscricaoCriada` + `primeiroNome`, `sobrenome`, `evento {nome, titulo, enderecoSite, status, dataInicio, dataTermino}`).

## Arquivos (alterados)
- `dominio/TokenInscricao.java`: `hashDe(token)` passa a ser `public` (busca por hash, token bruto nunca gravado).
- `aplicacao/porta/entrada/CasoUsoInscricao.java`: `consultar(token)` e record `Detalhe`.
- `aplicacao/porta/saida/PortaRepositorioInscricao.java` e `adaptador/saida/persistencia/AdaptadorRepositorioInscricao.java`: `buscarPorHashToken`.
- `adaptador/saida/persistencia/RepositorioInscricaoJpa.java`: `findByHashToken`.
- `aplicacao/servico/ServicoInscricao.java`: `consultar` (readOnly); token desconhecido vira `RecursoNaoEncontradoExcecao` (404 `NAO_ENCONTRADO`), sem ecoar o token.
- `modulo-autenticacao/.../configuracao/ConfiguracaoSeguranca.java`: `permitAll` para `POST /api/v1/inscricoes/consulta` (CSRF mantido).
- `modulo-aplicacao/src/test/.../application/InscricaoSiteIT.java`: 4 testes novos (token devolve só a própria inscrição sem token/hash; token desconhecido 404; sem CSRF 403; sem token 400 `ERRO_VALIDACAO`).

## Source IDs
- SPEC-API-32 (`docs-specs/site-inscricao-evento-spec.md:354`), SPEC-RN-28 (:108), SPEC-DEC-11 (:219), SPEC-SEG-01 (:469), SPEC-SEG-05 (:473), SPEC-SEG-10 (:478), SPEC-ERR-15 (:519), schema InscricaoDetalhe (:388).
- Plano: `docs-specs/implementation-slices.md` bloco S33.

## Não validado / pendências
- Limite de tentativas da consulta: a SPEC não pede; não foi aplicado. Busca por token tem 256 bits de entropia na semente, então força bruta é inviável.
- Log: o token não é logado pelo código novo (verificado por leitura; logging existente não tocado, SPEC-RSK-11).

## Próximo passo
S34 (lista de inscritos), depende de S29.
