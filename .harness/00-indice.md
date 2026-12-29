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
| S01 a S32 | concluídos (ver handoffs `NN-SXX-*.md`; C3 verde desde o S01) | ver `git log` | — |
| S33 | concluído (consulta por token, 156 testes C3 verdes) | a registrar | ver `33-S33-consulta-inscricao.md` |
| S34 | concluído (lista paginada de inscritos, 158 testes C3 verdes) | a registrar | ver `34-S34-lista-inscritos.md` |
| S35 | concluído (CSV de inscritos, 160 testes C3 verdes) | a registrar | ver `35-S35-csv-inscritos.md` |
| S37 | concluído (nome e sobrenome na criação rápida, 162 testes C3 verdes) | a registrar | ver `37-S37-nome-criacao-rapida.md` |
| S36 | concluído (matriz de acesso e CSRF, 166 testes C3 verdes) | a registrar | ver `36-S36-fechamento.md` |

- 09-S09-S10-convites.md: S09 e S10 concluidos (commit 749cca0).
- Próximo: S34 (lista de inscritos), depois S35, S37 e S36.
