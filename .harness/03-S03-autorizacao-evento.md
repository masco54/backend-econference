# S03 - Autorização por evento

## Status
Concluído. C1, C2, C3 e C4 passaram.

## Arquivos
- Novos (modulo-evento):
  - `aplicacao/servico/ServicoAcessoEvento.java`: `exigirOrganizador` (principal ou convidado ACEITO; senão 404) e `exigirPrincipal` (convidado ACEITO recebe 403 `ACESSO_NEGADO`; demais, 404). Consulta o banco a cada chamada, sem cache.
  - `dominio/ConviteOrganizador.java`, `dominio/SituacaoConvite.java` (PENDENTE, ACEITO, REVOGADO).
  - `aplicacao/porta/saida/PortaRepositorioConviteOrganizador.java`, `adaptador/saida/persistencia/RepositorioConviteOrganizadorJpa.java`, `AdaptadorRepositorioConviteOrganizador.java`.
- Alterados: `ServicoEvento` (obter e atualizar usam `exigirOrganizador`; criar rascunho segue exigindo ORGANIZADOR), `ServicoModalidade`, `ServicoLogoEvento` (enviar), `ServicoChecklistPublicacao` (consultar = organizador; publicar = principal), `ServicoEncerramentoEvento` (encerrar = principal).
- Teste unitário: `ServicoChecklistPublicacaoTest` (usa `ServicoAcessoEvento` real com mocks).
- IT novo: `modulo-aplicacao/src/test/.../application/AcessoEquipeEventoIT.java` (4 testes; convite semeado por SQL).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: exit 0.
- C3 `mvn -B verify` (log em `.harness\03-c3.log`): BUILD SUCCESS. 75 ITs e 10 unitários de evento, 0 falhas. `AcessoEquipeEventoIT` 4/4.
- C4 `mvn -B -q -DskipTests package`: exit 0. Subida com `--spring.profiles.active=local`: startup em 23,6 s; `GET /api/v1/autenticacao/saude` = 200; processo encerrado com `Stop-Process -Id`.

## Cobertura do Acceptance Criteria
- Convidado ACEITO: GET, PUT, modalidades e checklist = 200. Publicação e encerramento = 403 `ACESSO_NEGADO`.
- PENDENTE e estranho = 404. Administrador = 404.
- Revogação vale na requisição seguinte com o mesmo cookie.
- Não coberto por IT: logo (POST de convidado ACEITO). Usa `exigirOrganizador`, mesmo caminho do PUT.

## Source IDs
- SPEC-DEC-02, SPEC-RN-01..03, SPEC-SEG-02, SPEC-API-38, SPEC-ERR-01/02, SPEC-TST-02 (`docs-specs\site-inscricao-evento-spec.md`).
- PRD-EPI-01, PRD-PER-01/02 (`specs-econference\specs-site-inscricao-evento\prd-site-inscricao-evento.md`).

## Documentação
Nenhum documento em `docs-agents` ficou diretamente desatualizado por S03.

## Próximo passo
S04 (lock pessimista nas mutações do evento, plano linhas 198–212).
