# S17 — Publicação com endereço e período

## Status
Concluído (C1, C2, C3 e C4 validados).

## Arquivos alterados
- modulo-evento/src/main/java/com/econference/evento/dominio/ChecklistPublicacao.java: `calcular(evento, emailVerificado, possuiModalidadeAtiva, enderecoLivre, agora)`; novos itens `ENDERECO_SITE` e `PERIODO_INSCRICAO` (`periodoValido`).
- modulo-evento/src/main/java/com/econference/evento/aplicacao/servico/ServicoChecklistPublicacao.java: `publicar` reserva o endereço (`reservarEndereco`) após `publicarSeRascunho`; `enderecoLivre(evento)` (endereço presente, sem motivo de recusa e não ocupado por outro evento).
- Testes: ChecklistPublicacaoTest.java (+2 casos: endereço não livre e período inválido reprovam); ServicoChecklistPublicacaoTest.java (+2 casos: endereço de outro evento bloqueia; reserva duplicada 409 propaga).
- modulo-aplicacao/src/test/java/com/econference/application/EventoControladorIT.java: helper `prepararEventoCompleto` define site e período; novo IT `publicacoesParalelasDoMesmoEndereco_umPublicaOutroRecebe409EPermaneceRascunho` (ExecutorService + CountDownLatch; status {200, 409}; banco com um PUBLICADO e um RASCUNHO).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: EXIT=0.
- C2 `mvn -B test`: BUILD SUCCESS, 40 testes.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 115 ITs, 0 falhas. Logs com MailSendException esperado (sem SMTP nos testes).
- C4: package, app com perfil local, `/api/v1/autenticacao/saude` 200, processo parado pelo PID 19716. Primeira tentativa falhou por caminho com espaço no Start-Process (não é defeito do código).

## Premissas
- O IT de concorrência aceita 409 `ENDERECO_INDISPONIVEL` ou `CHECKLIST_INCOMPLETO` para o perdedor, pois a ordem de validação é não determinística.

## Não validado
- Documentação de API (Postman/docs-agents) não atualizada neste slice.

## Source IDs
- SPEC-RN-11 (linha 91), SPEC-RN-13 (linha 93), SPEC-RN-15 a 17 (linhas 95–97), SPEC-API-11 (linha 333), SPEC-API-35 (linha 357), SPEC-TST-03/05 (linhas 533, 535).

## Próximo passo
S18, conforme a seção 3 do plano.
