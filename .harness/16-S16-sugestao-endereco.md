# S16 — Sugestão de endereço

## Status
Concluído (C1, C2, C3 e C4 validados).

## Arquivos alterados
- modulo-evento/src/main/java/com/econference/evento/dominio/EnderecoSite.java: `sugerirBase(nome)` (sem acentos, minúsculas, hifenizado, ≤60; base curta (<3) recebe `-evento`; vazia vira `evento`) e `comSufixo(base, n)` (respeita 60 caracteres).
- modulo-evento/.../aplicacao/porta/entrada/CasoUsoSiteEvento.java e aplicacao/servico/ServicoSiteEvento.java: `sugerirEndereco(eventoId)` (somente leitura, exige organizador; sufixo `-2`, `-3`… enquanto reservado ou em uso por outro evento).
- modulo-evento/.../adaptador/entrada/web/ControladorSiteEvento.java: GET `/api/v1/eventos/{eventoId}/site/endereco/sugestao`.
- Novo DTO: modulo-evento/.../dto/resposta/SugestaoEnderecoResposta.java (`endereco`).
- Testes: modulo-evento/src/test/.../dominio/EnderecoSiteTest.java (+2 testes: sugestão e sufixo); modulo-aplicacao/src/test/.../SiteEventoIT.java (+1 teste: não grava, sufixo por uso e reservado `login-2`; helper `criarEventoNomeado`, removida constante `CORPO_EVENTO` não usada).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: exit 0 (.harness\16-S16-c1.log)
- C2 `mvn -B test`: BUILD SUCCESS, 36 testes (.harness\16-S16-c2.log)
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 114 testes, 0 falhas; SiteEventoIT 6/6 (.harness\16-S16-c3.log)
- C4: package PKG=0 (.harness\16-S16-c4-package.log); app iniciada com perfil local; `/api/v1/autenticacao/saude` 200; processo parado pelo PID 17972 (.harness\16-S16-c4-app.log).

## Premissas
- "Curto" (SPEC-API-13) interpretado como base com menos de 3 caracteres (mínimo de formato RN-15). Confirmar se a intenção era um limite maior.

## Não validado
- Documentação de API (Postman/docs-agents) não atualizada neste slice.

## Source IDs
- SPEC-RF-09 (linha 57), SPEC-API-13 (linha 335), SPEC-RN-15 a 17 (linhas 95–97); PRD-ESC-06.

## Próximo passo
S17 (publicação com endereço e período), depende de S15 e S13.
