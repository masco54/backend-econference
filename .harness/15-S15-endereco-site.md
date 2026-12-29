# S15 — Endereço do site

## Status
Concluído (C1, C2, C3 e C4 validados).

## Arquivos criados
- modulo-evento/src/main/java/com/econference/evento/dominio/EnderecoSite.java (normalização, formato 3–60 `[a-z0-9]+(-[a-z0-9]+)*`, 21 nomes reservados RN-16)
- modulo-evento/src/main/java/com/econference/evento/dominio/DisponibilidadeEndereco.java
- modulo-evento/src/main/java/com/econference/evento/aplicacao/porta/entrada/CasoUsoSiteEvento.java
- modulo-evento/src/main/java/com/econference/evento/aplicacao/servico/ServicoSiteEvento.java
- modulo-evento/src/main/java/com/econference/evento/adaptador/entrada/web/ControladorSiteEvento.java (PUT /api/v1/eventos/{eventoId}/site; GET .../endereco/disponibilidade?endereco=)
- modulo-evento/src/main/java/com/econference/evento/adaptador/entrada/web/dto/requisicao/RequisicaoSiteEvento.java
- modulo-evento/src/main/java/com/econference/evento/adaptador/entrada/web/dto/resposta/DisponibilidadeEnderecoResposta.java
- modulo-evento/src/test/java/com/econference/evento/dominio/EnderecoSiteTest.java (8 testes unitários)
- modulo-aplicacao/src/test/java/com/econference/application/SiteEventoIT.java (5 ITs)

## Arquivos alterados
- dominio/Evento.java: campo `enderecoSite` (endereco_site, 60) e `definirEndereco`
- aplicacao/porta/saida/PortaRepositorioEvento.java: `reservarEndereco`, `buscarEventoComEnderecoPublicado`
- adaptador/saida/persistencia/AdaptadorRepositorioEvento.java e RepositorioEventoJpa.java: insert nativo em evento.enderecos_publicados; DataIntegrityViolation -> 409 ENDERECO_INDISPONIVEL
- adaptador/entrada/web/dto/resposta/EventoResposta.java e mapeador/MapeadorEvento.java: campo `enderecoSite`

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: OK (.harness\15-S15-c1.log)
- C2 `mvn -B test`: BUILD SUCCESS, 34 testes no módulo evento (.harness\15-S15-c2.log)
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 113 testes, 0 falhas; SiteEventoIT 5/5 (.harness\15-S15-c3.log)
- C4 `mvn package -DskipTests`: PKG=0. App iniciada com perfil local; `/api/v1/autenticacao/saude` retornou 200 `{"module":"autenticacao","status":"up"}`. Processo parado pelo PID (logs: .harness\15-S15-c4-app.log, 15-S15-c4-app.err.log).

## Não validado
- Status HTTP do parâmetro `endereco` ausente no GET de disponibilidade (esperado 400 pelo handler global; sem teste).
- Ordem de checagem em `definirEndereco` (estado antes de formato) não testada isoladamente.

## Source IDs
- SPEC-RN-15, RN-16 (linha 96 da SPEC), RN-17 (linha 97); API-11 (linha 333), API-12 (linha 334), API-13 (linha 335, sugestão, S16).

## Próximo passo
S16 (sugestão de endereço, API-13), depende de S15.
