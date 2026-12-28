# S00 — Harness Engineering (handoff)

Data: 2026-12-28. Branch: `001-event-basic-config`. Sem código de produção alterado.

## Resultado

- **Status:** S00 concluído no escopo de seu Acceptance Criteria (baseline registrado com falhas pré-existentes; nenhum arquivo de produção alterado).
- **Gate C3 vermelho (pré-existente, fora do S00):** `mvn -B verify` falha no Failsafe. Todos os `*IT` do `modulo-aplicacao` (AutenticacaoControladorIT 20/20 erros, CriacaoRapidaControladorIT 6/6, EventoControladorIT 35/35, e demais) falham com `NoSuchBeanDefinitionException: H2ConsoleProperties`.
- **Causa raiz:** `modulo-autenticacao\src\main\java\com\econference\autenticacao\configuracao\ConfiguracaoSeguranca.java:55` (`ignoringRequestMatchers(PathRequest.toH2Console())`) e `:73` (`requestMatchers(PathRequest.toH2Console()).permitAll()`). O matcher é avaliado em toda requisição, mas no contexto de teste (PostgreSQL via Testcontainers; H2 só está no classpath como `runtime`) o console H2 não está habilitado, então o bean não existe e toda requisição HTTP dá erro.
- **Por que não foi corrigido aqui:** o conserto toca configuração de segurança (`ConfiguracaoSeguranca`) e está fora do escopo do S00. Pela condição de parada 7 (teste existente falha por motivo fora do slice) e 5 (segurança), a decisão é humana.
- **Proposta de conserto (não aplicada):** condicionar os matchers do console H2 à propriedade `spring.h2.console.enabled` (ou usar `AntPathRequestMatcher("/h2-console/**")`), mantendo a regra de segurança. Requer aprovação.

## Gates

| Comando | Resultado |
| :--- | :--- |
| C1 `mvn -B -q clean test-compile` | Passou (EXIT 0), antes e depois das alterações |
| C2 `mvn -B test` | Passou: utilitario 3, autenticacao 3, evento 10; BUILD SUCCESS |
| C3 `mvn -B verify` | **Falhou** (EXIT 1): unitários passam; `*IT` falham por causa acima. Log em `00-baseline-verify.log` (contém saída de teste, sem segredos conhecidos) |
| C4 `mvn -B -DskipTests package` | BUILD SUCCESS |
| C4 boot `java -jar ... --spring.profiles.active=local` + `GET /api/v1/autenticacao/saude` | **200** `{"status":"up","module":"autenticacao"}`; processo encerrado pelo PID |

- Docker: o daemon não estava ativo no início (`docker info`: pipe inexistente). Iniciei o Docker Desktop; passou a responder (Server 28.5.1). Os `*IT` executaram, mas falharam pela causa acima.
- Log bruto do boot continha senha gerada pelo Spring; foi removido e não foi versionado.
- Observação: `.harness\` não estava no `.gitignore`; não foi alterado (fora do slice).

## Aprovações e premissas registradas

- Plano aprovado (masco54, 2026-12-28); PRD e SPEC aprovados com condições.
- SPEC-QA-18 autorizou: `modulo-evento`, contratos REST e CORS da SPEC, OWASP Java HTML Sanitizer e `.harness\`.
- Pendências antes do lançamento: PRD-QA-01, SPEC-QA-09, SPEC-QA-19, risco SPEC-RSK-10.

Source IDs: `docs-specs\implementation-slices.md:144-156` (S00); `docs-specs\site-inscricao-evento-spec.md:527-550` (§11); `docs-specs\site-inscricao-evento-spec.md:620` (SPEC-QA-18).

## Slices bloqueados

Todos os slices S01 a S37 e S36 exigem C3 verde para serem concluídos (DoD da seção final do plano). Com o C3 vermelho por falha pré-existente, ficam **bloqueados** até decisão humana sobre o conserto do `ConfiguracaoSeguranca`. Nenhum foi implementado nesta rodada.

## Próximo passo

1. Aprovar (ou rejeitar) o conserto de `ConfiguracaoSeguranca` para o console H2 (condicional à propriedade do console). Após aprovação, reexecutar C3 e registrar a linha de base verde.
2. Então iniciar S01 (`V2__site_inscricao_equipe.sql`), seguindo `docs-specs\implementation-slices.md` §3 e o bloco S01.
