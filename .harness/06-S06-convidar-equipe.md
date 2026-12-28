# S06 — Convidar e listar equipe

## Status
Concluído. C1, C2, C3 e C4 validados.

## Validações
- C1 `mvn -B -q clean test-compile`: OK.
- C2 `mvn -B test`: OK (testes unitários).
- C3 `mvn -B verify` (Docker/Testcontainers): BUILD SUCCESS, 84 testes em modulo-aplicacao, 0 falhas. Log: `.harness\06-c3-verify.log`.
- C4 `mvn -B -q -DskipTests package` OK (`.harness\06-c4-package.log`); app com `--spring.profiles.active=local` respondeu `GET /api/v1/autenticacao/saude` 200 `{"module":"autenticacao","status":"up"}`; processo encerrado. Logs: `06-c4-app.*.log`.

## Arquivos
- Domínio: `ConviteOrganizador` (novo/reconvidar/situacaoEm, PRAZO 7 dias), `SituacaoConviteExibida` (PENDENTE, ACEITO, REVOGADO, EXPIRADO derivado), `TokenConvite` (32 bytes SecureRandom, base64url, hash SHA-256), `ConviteEquipe`, `AuditoriaEquipe` (`evento.auditoria_equipe`), `AcaoAuditoriaEquipe`.
- Aplicação: `ServicoEquipe` (listar, convidar), `CasoUsoGerenciarEquipe`, `ConviteEquipeCriado` (evento in-memory; toString sem token), `PortaRepositorioAuditoriaEquipe`, portas do `PortaRepositorioConviteOrganizador` estendidas.
- Adaptadores: `ControladorEquipeEvento` (`GET/POST /api/v1/eventos/{eventoId}/equipe[/convites]`), DTOs `RequisicaoConviteEquipe`, `ConviteResposta`, `ListaConvitesResposta`, `MapeadorEquipe`, persistência JPA de auditoria e convites.
- Utilitário: `PortaIdentidadeUsuario.IdentidadeUsuario` ganhou `email`; autenticação mapeia `user.getEmail()`.
- Testes: `AcessoEquipeEventoIT` (novos casos de convite, reuso de REVOGADO/EXPIRADO, 403/404, 400), `ServicoChecklistPublicacaoTest` (construtor).

## Regras aplicadas
- Principal = `eventos.organizador_id`; listagem exige principal (convidado 403, estranho 404).
- Convite: e-mail normalizado (trim + lowercase); CONVITE_PROPRIO_EMAIL; CONVITE_JA_ATIVO; EVENTO_ENCERRADO; REVOGADO/EXPIRADO reaproveitam a linha (UNIQUE evento+email).
- Logs sem e-mail nem token.

## Source IDs
- SPEC API-01 a API-07, DAD-06, DAD-11, SEG (tokens e auditoria), ERR (ERRO_VALIDACAO 400).
- Plano: `docs-specs\implementation-slices.md` bloco S06.

## Decisões
- `enderecoSite` permanece nulo até S15.
- Listagem assumida como principal-only (não re-verificada contra SPEC além da análise anterior).

## Próximo passo
S07 (listener de e-mail em `ConviteEquipeCriado`, AFTER_COMMIT).
