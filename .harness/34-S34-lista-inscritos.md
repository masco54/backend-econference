# S34 - Lista de inscritos

## Status
Concluído. C1 ok (compilação dentro do C3); C3 `mvn -B verify` BUILD SUCCESS (158 testes, 0 falhas; log `c3-S34.log`); C4 ok (package exit 0; `/api/v1/autenticacao/saude` 200; `GET /api/v1/eventos/{id}/inscricoes` sem login 401).

## Arquivos (criados)
- `modulo-evento/.../dominio/PaginaInscricoes.java`.
- `modulo-evento/.../adaptador/entrada/web/ControladorInscritosEvento.java` (`GET /api/v1/eventos/{eventoId}/inscricoes`, `pagina`/`tamanho`).
- `modulo-evento/.../adaptador/entrada/web/dto/resposta/InscritoResposta.java` (schema Inscrito) e `PaginaInscritosResposta.java`.

## Arquivos (alterados)
- `aplicacao/porta/entrada/CasoUsoInscricao.java`: `listarInscritos` e records `InscritoResumo`, `PaginaInscritos`.
- `aplicacao/porta/saida/PortaRepositorioInscricao.java`, `adaptador/saida/persistencia/AdaptadorRepositorioInscricao.java`, `RepositorioInscricaoJpa.java`: `listarDoEvento` (ordem `criadoEm` desc, desempate por id).
- `aplicacao/servico/ServicoInscricao.java`: injeta `ServicoAcessoEvento`; `exigirOrganizador` (principal e convidado aceito; não membro 404); tamanho limitado a 50; nome da modalidade resolvido no evento.
- `modulo-aplicacao/src/test/.../InscricaoSiteIT.java`: 2 testes (ordem, paginação e teto de 50; convidado vê e não membro recebe 404); helper `entrar(email)` extraído de `organizador()`, e `convidadoAceito(eventoId)`.

## Source IDs
- SPEC-RF-21 (`docs-specs/site-inscricao-evento-spec.md:69`), SPEC-API-33 (:355), SPEC-SEG-02 (:470), SPEC-SEG-10 (:478), SPEC-RNF-06 (:129), schema Inscrito (:389), paginação máx. 50 (:316).
- `ServicoAcessoEvento.java:43`; padrão de listagem em `ControladorNoticia.java:33`.

## Não validado / pendências
- Ordem por `criado_em` (igual a `inscritoEm`); empates em mesmo instante são desempatados por id.
- Não há teste de convidado revogado e de ADMINISTRADOR; cobertura de matriz completa fica para S36.

## Próximo passo
S35 (CSV de inscritos), depende de S34.
