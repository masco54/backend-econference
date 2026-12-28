# .harness — continuidade da implementação (SPEC-EVT-BE-002 / plano implementation-slices.md)

Índice de handoffs por slice. Cada slice grava `NN-SXX-<nome>.md` com: arquivos alterados, nomes criados, comandos e resultados, o que não foi validado, Source IDs (`caminho:linha`) e próximo passo.

## Gates e premissas (S00)

- Plano aprovado pelo usuário (masco54) em 2026-12-28; PRD e SPEC aprovados com condições (SPEC-QA-18: autorizados `modulo-evento`, contratos REST e CORS da SPEC, OWASP Java HTML Sanitizer, `.harness\`).
- Pendências antes do lançamento (não bloqueiam implementação): PRD-QA-01 (métricas), SPEC-QA-09 (retenção/LGPD), SPEC-QA-19 (topologia de produção), risco SPEC-RSK-10 (política provisória).
- Branch de trabalho: `001-event-basic-config` (sem push, sem troca de branch).
- Docker: o daemon não estava ativo no início; o Docker Desktop foi iniciado e respondeu (versão 28.5.1). C3 exige Docker ativo.
- Ambiente: Java 24.0.1, Maven 3.9.12.

## Status por slice

| Slice | Status | Commit | Observação |
| :--- | :--- | :--- | :--- |
| S00 | concluído (baseline registrado); C3 vermelho pré-existente | a registrar | ver `00-S00-harness.md` |
| S01 a S37 | bloqueados: exigem C3 verde (falha pré-existente em `ConfiguracaoSeguranca`, decisão humana) | — | ver `00-S00-harness.md` |

- 09-S09-S10-convites.md: S09 e S10 concluidos (commit 749cca0). Proximo: S11.
