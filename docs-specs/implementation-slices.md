# Plano de implementação por slices

> **LIBERADO COM CONDIÇÕES.** PRD (v0.2) e SPEC (v0.2) foram **aprovados com condições** pelo usuário (masco54) em 2026-12-28; antes do lançamento, preencher métricas e evidências (PRD-QA-01). Estão autorizados: alterar o `modulo-evento`, os contratos REST e o CORS da SPEC, o OWASP Java HTML Sanitizer e `.harness\`. A aprovação deste plano foi registrada em 2026-12-28 (masco54). O front referencia os slices como `BE/Sxx`.

## 1. Identificação e fontes

| Campo | Valor |
| :--- | :--- |
| Entrega | Organizador convidado, período de inscrição, site do evento e inscrição (back-end) |
| Raiz | `C:\Users\marco\projetos econference\back-econference` (caminhos abaixo são relativos a ela) |
| SPEC (canônica técnica) | `docs-specs\site-inscricao-evento-spec.md`, SPEC-EVT-BE-002 v0.2, **aprovada com condições** |
| PRD (autoridade de negócio) | `..\specs-econference\specs-site-inscricao-evento\prd-site-inscricao-evento.md`, PRD-EVT-002 v0.2, **aprovado com condições** |
| Estado atual | código em `back-econference` |
| Convenções e governança | `RULES.md` (prevalece), `AGENTS.md`, `docs-agents\` |
| Estrutura | `..\specs-econference\03 - implementation-slice.template.md` |
| Aprovadores | Usuário (masco54): PRD e SPEC, 2026-12-28 |

## 2. Condições comuns

| Condição | Regra ou fonte |
| :--- | :--- |
| Gates | PRD e SPEC aprovados com condições; `.harness\` autorizado; plano aprovado pelo usuário (masco54) em 2026-12-28 |
| Autorizações (`RULES.md` §1, §5.2) | Concedidas (SPEC-QA-18): `modulo-evento`, contratos REST e CORS da SPEC, OWASP Java HTML Sanitizer; `RULES.md` §1 já inclui o `modulo-evento`. Mudança além do previsto na SPEC, inclusive de cookie ou outra dependência, exige nova aprovação |
| Fatias (`RULES.md` §4) | Não misturar mudança de schema e de contrato: por isso o schema fica só na S01 |
| Segredos | Nunca copiar valores de `application.yml`; nenhum segredo real no repositório (`RULES.md` §5.3) |
| Nomes e contratos | pt-BR (SPEC-RNF-08); hexagonal; contratos entre módulos em `modulo-utilitario\...\contrato` |
| Nomes novos | Usar os da SPEC (`ServicoAcessoEvento`, `PortaContaConvidado`, `PortaNotificacaoEmail`, tabelas, `V2__site_inscricao_equipe.sql`). Os demais seguem `docs-agents\convenções.md` e são registrados no handoff |
| Commits | `feat:`, `fix:`, `refactor:`; um slice por commit |

### 2.1 Estado atual (AS-IS / GAP / TO-BE)

| Área | AS-IS | GAP | TO-BE |
| :--- | :--- | :--- | :--- |
| Arquitetura atual | Monólito Maven: utilitario, autenticacao, evento, aplicacao. `modulo-evento` depende só de utilitario. Portas em `contrato` | Sem equipe, site, conteúdo ou inscrição; sem portas de conta de convidado e de notificação | Tudo no `modulo-evento`; adaptadores no autenticacao (SPEC-DEC-01) |
| Componentes afetados | Posse só por `organizadorId` (`buscarDoOrganizador` em 5 serviços); `ChecklistPublicacao`; `ModalidadeInscricao.atualizar` só aumenta quantidade; `Evento` salvo com todas as colunas | Autorização por evento, lock, novos campos e regras | SPEC §6 "Alterado" |
| Integrações | SMTP (`AdaptadorEnvioEmailSpring`, `@Async`, engole `MessagingException`); `OuvinteEmailVerificacao` em `AFTER_COMMIT`; logo em disco | E-mails de convite e inscrição; imagens; sanitizador | SPEC-DEC-08 a 10 |
| Contratos públicos | Cookie `auth_token`; CSRF em toda escrita; `permitAll` de autenticação, `criacao-rapida`, saúde e logo; CORS expõe só `Retry-After`; `criacao-rapida` não coleta nome e sobrenome | Rotas públicas de site, convite, inscrição e imagem; `Content-Disposition`; links por fragmento; nome obrigatório | SPEC-SEG-01, SPEC-DEC-11, 15, SPEC-API-49 |
| APIs | `/api/v1/eventos` (CRUD, checklist, publicação, encerramento, logo, administração), `/modalidades`, `/criacao-rapida`; JSON/UUID inválido dá `500` | SPEC-API-01 a 34 e 39 a 48 novas; 35 a 38 e 49 alteradas | SPEC §8 |
| Banco de dados | Só `V1`; PostgreSQL padrão, H2 no perfil `local`; `ddl-auto: validate` | Colunas e tabelas de SPEC-DAD-01 a 11 | `V2` aditiva e portável (SPEC-DEC-13) |
| Testes existentes | `*IT` em `modulo-aplicacao` (Autenticacao, CriacaoRapida, Evento, ExecutorBootstrapAdmin, MigracaoV1); unitários em evento (4), autenticacao (2) e utilitario (`ServicoLimiteTaxaTest`) | Sem cobertura das funções novas; testes de publicação vão quebrar na S17 e os de criação rápida na S37 | SPEC-TST-01 a 15 |
| Pontos de risco | E-mail comparado com caixa (`RepositorioUsuarioJpa`); e-mail em MDC; credenciais padrão em `application.yml`; `IdentidadeUsuario` sem e-mail; `FiltroAutenticacaoJwt.hashToken` inacessível ao `modulo-evento` | SPEC-RSK-01 a 09; locks não comprovados em H2; concorrência exige Docker | Concorrência validada só em PostgreSQL; mitigar nos slices; parar se não for possível |

## 3. Ordem e dependências

Ordem cronológica: a numérica, exceto a S37, executada antes da S36. Só as dependências listadas são obrigatórias. Não há bloqueio por QA ou gap: a coluna "Decisões" indica as já resolvidas (SPEC §16, §3.3 abaixo) que o slice aplica.

| ID | Resultado observável | Depende de | Decisões |
| :--- | :--- | :--- | :--- |
| S00 | Harness, baseline e gates registrados | — | — |
| S01 | Schema `V2` aplicado | S00 | — |
| S02 | Erros de entrada padronizados | S00 | — |
| S03 | Autorização por evento | S01 | — |
| S04 | Lock nas mutações do evento | S03 | G8 |
| S05 | "Meus Eventos" com eventos de convidado | S01, S03 | — |
| S06 | Convidar e listar equipe | S02, S04 | QA-03, 06, 17 |
| S07 | E-mail de convite | S06 | G2, G5 |
| S08 | Reenviar e revogar | S07 | QA-04, 05 |
| S09 | Consultar convite pelo token | S02, S06 | QA-06 |
| S10 | Ativar conta pelo convite | S05, S09 | QA-06 |
| S11 | Aceitar convite logado | S05, S09 | QA-06 |
| S12 | Período no rascunho (e uma vez em publicado sem período) | S02, S04 | QA-13, 20, G7 |
| S13 | Prorrogação | S12 | QA-20, G7 |
| S14 | Modalidades após publicar | S04 | — |
| S15 | Endereço do site (e uma vez em publicado sem endereço) | S02, S04, S05 | QA-13, 14 |
| S16 | Sugestão de endereço | S15 | — |
| S17 | Publicação exige endereço e período | S12, S15 | QA-15, 16 |
| S18 | Envio e leitura de imagens | S02, S03 | — |
| S19 | Sanitizador | S00 | QA-18 |
| S20 | CRUD de notícias | S18, S19 | G6 |
| S21 | Publicar notícias | S20 | QA-10 |
| S22 | CRUD de páginas | S18, S19 | G1, G6 |
| S23 | Publicar e ordenar páginas | S22 | — |
| S24 | Exclusão de rascunho limpa arquivos | S18 | — |
| S25 | Site público: início | S12, S17, S23 | — |
| S26 | Notícias e páginas públicas | S21, S25 | — |
| S27 | Modalidades públicas | S14, S25 | QA-12 |
| S28 | Prévia | S26, S27 | QA-11 |
| S29 | Inscrição confirmada | S14, S25 | QA-02, 07, G4 |
| S30 | E-mail de inscrição | S07, S29 | G5 |
| S31 | E-mail repetido reenvia o link | S30 | QA-07 |
| S32 | Limite por IP | S31 | QA-08, G3 |
| S33 | Consulta da inscrição | S29 | — |
| S34 | Lista de inscritos | S29 | — |
| S35 | CSV | S34 | — |
| S37 | Nome e sobrenome na criação rápida | S00 | QA-16 |
| S39 | Campo template no design do site | S38 | — |
| S36 | Fechamento e regressão | S01 a S35, S37, S39 | — |

### 3.1 SPEC-API → slice

| API | Slice | API | Slice | API | Slice |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 01, 02 | S06 | 14–18 | S20 | 35 | S17 |
| 03, 04 | S08 | 19, 20 | S21 | 36, 37 | S05 |
| 05 | S09 | 21–25 | S22 | 38 (permissão) | S03 |
| 06 | S10 | 26–28 | S23 | 38 (modalidades) | S14 |
| 07 | S11 | 29, 39 | S18 | 40–42 | S26 |
| 08, 09 | S12 | 30 | S25 | 43 | S27 |
| 10 | S13 | 31 | S29 (completa em S31, S32) | 44–48 | S28 |
| 11, 12 | S15 | 32 | S33 | 49 | S37 |
| 13 | S16 | 33 / 34 | S34 / S35 | | |

### 3.2 Cobertura (nenhum ID órfão)

| Família | ID → slice(s) |
| :--- | :--- |
| SPEC-RF | 01 S06,S07; 02 S09,S10; 03 S11; 04 S03,S05; 05 S06,S08; 06 S06,S08,S10,S11; 07 S12,S13; 08 S14; 09 S15,S16; 10 S17; 11 S25; 12 S20,S21,S26; 13 S22,S23,S26; 14 S18; 15 S28; 16 S27; 17 S29; 18 S31; 19 S30; 20 S33; 21 S34; 22 S35; 23 S24; 24 S37; 25 S12,S15 |
| SPEC-RN | 01 S03; 02 S03,S11; 03 S03,S08; 04 S06,S08; 05 S06; 06 S06,S08–S11; 07 S09–S11; 08 S06,S08; 09 S08; 10 S12,S13; 11 S12,S17; 12 S12,S13; 13 S17; 14 S25,S29; 15 S15,S17; 16 S15; 17 S15,S17; 18 S14; 19 S20–S23,S26,S28; 20 S22; 21 S25; 22 S05,S25; 23 S29; 24 S29,S31; 25 S29; 26 S29,S30; 27 S30; 28 S33; 29 S32; 30 S37; 31 S12,S15; 32 S12,S13; 33 S12,S13; 34 S20,S22 |
| SPEC-RNF | 01 S12,S30,S35; 02 S19; 03 S06,S29; 04 S29; 05 S32; 06 S29,S34,S35; 07 S20,S22; 08 S36 |
| SPEC-SEG | 01 S09,S10,S18,S25,S29,S33; 02 S03; 03 S09,S29,S36; 04 S32; 05 S06,S29,S33; 06 S07,S19,S30; 07 S18; 08 S35; 09 S29; 10 S25,S33–S35; 11 S06–S08,S10,S30,S36; 12 S31 |
| SPEC-DAD | 01–11 schema em S01. Mapeamento: 01 S05,S12; 02 S03; 03 S14; 04 S15; 05 S15,S17; 06 S03,S06; 07 S29; 08 S20; 09 S22; 10 S18; 11 S06 |
| SPEC-ERR | 01,02 S03; 03 S09–S11; 04 S11; 05 S06,S08,S10,S11; 06 S10; 07 S12,S13; 08 S12,S14,S15; 09 S15,S17; 10 S22; 11 S29; 12 S31; 13 S32; 14 S07,S30; 15 S33; 16 S18; 17 S25,S26; 18 S12,S13; 19 S12,S13 |
| SPEC-TST | 01 S06–S11; 02 S03,S36; 03 S12,S13,S17; 04 S14; 05 S15–S17; 06 S25,S28; 07 S18–S23; 08 S29; 09 S31,S32; 10 S30,S33; 11 S34,S35; 12 S01,S24; 13 S02,S35,S36; 14 S04,S11,S12,S15; 15 S37 |
| SPEC-DEC | 01 S07,S09; 02 S03; 03 S06; 04 S29–S31; 05 S29; 06 S04; 07 S15,S17; 08 S07,S30; 09 S19; 10 S18; 11 S07,S25,S33; 12 S32; 13 S01; 14 S10; 15 S02,S29,S35; 16 S12,S15 |

### 3.3 Lacunas das fontes (todas resolvidas)

| Gap | Resolução | Slice |
| :--- | :--- | :--- |
| G1 | Endereço de página: mesmo formato do endereço do evento, 1 a 60 (REF-RN-46) | S22 |
| G2 | `enviado_em` é a data do último envio ou reenvio; a lista mostra também o aceite (REF-RN-47) | S06, S07 |
| G3 | Requisição mal formada não conta no limite (REF-RN-48) | S32 |
| G4 | Segredo de inscrição com padrão só em desenvolvimento, perfil `local` (REF-RN-49) | S29 |
| G5 | Logs novos não guardam e-mail; SPEC-SEG-11 vale só para eles; o logging existente não é tocado (SPEC-RSK-11) | S07, S36 |
| G6 | Limite de 100.000 medido no conteúdo sanitizado e gravado | S20, S22 |
| G7 | Salvar período exige data de início do evento: `409 EVENTO_SEM_DATA_INICIO` (REF-RN-54) | S12, S13 |
| G8 | Coberta por SPEC-TST-14 | S04 |

## 4. Contrato de cada slice

**Vale para todos os slices**

- **Comandos** (PowerShell, na raiz; `AGENTS.md`):
  - **C1** `mvn -B -q clean test-compile`
  - **C2** `mvn -B test`
  - **C3** `mvn -B verify` (exige Docker; sem Docker, registrar "não validado" e não concluir)
  - **C4** `mvn -B -DskipTests package`; `java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar --spring.profiles.active=local`; `curl http://localhost:8080/api/v1/autenticacao/saude` (200; encerrar o processo pelo PID)
  - `-pl modulo-aplicacao -Dit.test=...` (`docs-agents\testes.md`) não foi verificado e, sem `-am`, pode usar jars antigos. O gate é C3 completo.
- **Prefixos:** `[EV]` `modulo-evento\src\main\java\com\econference\evento`; `[AU]` `modulo-autenticacao\src\main\java\com\econference\autenticacao`; `[UT]` `modulo-utilitario\src\main\java\com\econference\utilitario`; `[RES]` `modulo-aplicacao\src\main\resources`; `[IT]` `modulo-aplicacao\src\test\java\com\econference\application`; `[EVT]` `modulo-evento\src\test\java\com\econference\evento`.
- **"Novo recurso"** (arquivos novos, apenas os necessários): controlador e DTOs em `[EV]\adaptador\entrada\web`; casos de uso e portas em `[EV]\aplicacao\porta`; serviço em `[EV]\aplicacao\servico`; entidade em `[EV]\dominio`; repositório em `[EV]\adaptador\saida\persistencia`; `*IT` novo em `[IT]`.
- **Leitura:** buscar cada Source ID na SPEC e ler só a linha ou o bloco `### SPEC-DEC-xx`. Ler §8.1 em todo slice com API, e em §8.3 só os schemas citados.
- **Rollback padrão:** reverter o commit do slice. A `V2` permanece (SPEC §14). Nunca apagar tabelas com inscrições.
- **Continuidade:** registrar em `.harness\` arquivos alterados, nomes criados, comandos, resultados, o não validado e o próximo passo.

### S00 - Harness Engineering

- **Objetivo:** preparar a verificação e registrar os gates, sem alterar código de produção.
- **Dependências:** nenhuma.
- **Source IDs:** `PRD:` §13, PRD-QA-01, 02. `SPEC:` §11, §18, SPEC-QA-09, 18, 19, SPEC-TST-12.
- **Acceptance Criteria:**
  - [ ] Aprovação com condições do PRD e da SPEC e autorizações de SPEC-QA-18 registradas
  - [ ] Aprovação deste plano registrada (sem ela, não iniciar a S01)
  - [ ] Pendências antes do lançamento registradas (PRD-QA-01, SPEC-QA-09, 19)
  - [ ] Baseline de C1 a C4 registrado, com falhas pré-existentes e disponibilidade do Docker
  - [ ] Nenhum arquivo de produção alterado
- **Validações:** C1, C2, C3, C4.
- **Artefatos:** `.harness\` (novo; autorizado, fluxo AI-PDLC §4): evidências, handoff e decisões. Opcional, se a escrita de teste estiver autorizada: suporte de IT (novo, em `[IT]`) com usuário por papel e CSRF, a partir dos helpers de `[IT]\EventoControladorIT.java`, sem alterá-lo.

### S01 - Schema V2

- **Objetivo:** criar a migração aditiva com todo o modelo novo, sem mudar código nem contrato.
- **Dependências:** S00.
- **Source IDs:** `PRD:` PRD-ESC-01 a 14. `SPEC:` §7 (SPEC-DAD-01 a 11), SPEC-DEC-05, 07, 13, SPEC-TST-12.
- **Acceptance Criteria:**
  - [ ] Colunas, tabelas, `CHECK`, `UNIQUE`, FKs, cascatas e índices conforme §7
  - [ ] Um `ALTER TABLE` por coluna; sem índice parcial; `VARCHAR(100000)`, não `TEXT`
  - [ ] Aplica em PostgreSQL e H2; `V1` intacta; testes existentes passam
  - [ ] Tabela de migrações de `docs-agents\database.md` atualizada
- **Validações:** C1–C4; IT novo verifica tabelas, `vagas_ocupadas` e unicidades.
- **Arquivos candidatos:** `[RES]\db\migration\V2__site_inscricao_equipe.sql` (novo); `[IT]` (IT de migração, novo; referência `MigracaoV1IT.java`); `[RES]\db\migration\V1__criar_schema_inicial.sql` (só leitura); `docs-agents\database.md`.
- **Rollback:** a `V2` aplicada não é editada em ambiente real (criar versão nova). Recriar banco de desenvolvimento exige autorização.

### S02 - Erros de entrada padronizados

- **Objetivo:** responder `400` a entrada malformada e permitir códigos novos com o status correto.
- **Dependências:** S00.
- **Source IDs:** `PRD:` PRD-RNF-10. `SPEC:` SPEC-DEC-15, SPEC-RNF-08, §8.1, SPEC-TST-13.
- **Acceptance Criteria:**
  - [ ] JSON malformado e parâmetro ou UUID inválido retornam `400 ERRO_VALIDACAO` (hoje `500`)
  - [ ] É possível responder `400` com código próprio e `detalhes`, e `403` com código próprio
  - [ ] Códigos existentes inalterados
- **Validações:** C1–C4; IT em rota existente.
- **Arquivos candidatos:** `[UT]\excecao\ManipuladorExcecoesGlobal.java`; exceções novas em `[UT]\excecao`; `[IT]` novo.

### S03 - Autorização por evento

- **Objetivo:** convidado `ACEITO` gere o evento; ações exclusivas continuam do principal.
- **Dependências:** S01.
- **Source IDs:** `PRD:` PRD-EPI-01, PRD-PER-01, 02. `SPEC:` SPEC-DEC-02, SPEC-RN-01 a 03, SPEC-SEG-02 e tabela de posse (§9), SPEC-API-38, SPEC-ERR-01, 02, SPEC-TST-02.
- **Acceptance Criteria:**
  - [ ] `ServicoAcessoEvento.exigirOrganizador/exigirPrincipal` consulta o banco, sem cache nem claim
  - [ ] Convidado aceito: `GET`/`PUT` do evento, logo, modalidades e checklist
  - [ ] Convidado em publicação e encerramento: `403 ACESSO_NEGADO`
  - [ ] Pendente, revogado, estranho e administrador: `404`; revogação vale na requisição seguinte com o mesmo cookie
  - [ ] Criar rascunho continua exigindo `ORGANIZADOR`; `EMAIL_VERIFICADO` continua sendo o do principal
- **Validações:** C1–C4; IT semeia o convite por SQL.
- **Arquivos candidatos:** `[EV]\aplicacao\servico\`: `ServicoEvento`, `ServicoModalidade`, `ServicoLogoEvento`, `ServicoChecklistPublicacao`, `ServicoEncerramentoEvento` (`.java`) e `ServicoAcessoEvento` (novo); entidade e repositório de `convites_organizador` (novos); `[EVT]\aplicacao\servico\ServicoChecklistPublicacaoTest.java`.

### S04 - Lock nas mutações do evento

- **Objetivo:** impedir que escrita concorrente sobrescreva status ou dados.
- **Dependências:** S03.
- **Source IDs:** `PRD:` PRD-RNF-04. `SPEC:` SPEC-DEC-06, SPEC-TST-14.
- **Acceptance Criteria:**
  - [ ] Publicar, encerrar, `PUT` do evento, logo e modalidades carregam o evento com `PESSIMISTIC_WRITE`
  - [ ] Ordem: evento, depois modalidade; atualizações condicionais mantidas
  - [ ] Teste concorrente em PostgreSQL: escrita atrasada não reverte `ENCERRADO` (SPEC-TST-14)
  - [ ] Slices seguintes que mutam o evento (S06, S08, S10 a S13, S15) usam o mesmo carregamento
- **Validações:** C1–C4.
- **Arquivos candidatos:** `[EV]\aplicacao\porta\saida\PortaRepositorioEvento.java`; `[EV]\adaptador\saida\persistencia\RepositorioEventoJpa.java`, `AdaptadorRepositorioEvento.java`; `ServicoAcessoEvento` e os serviços da S03.

### S05 - "Meus Eventos" do convidado

- **Objetivo:** listar eventos próprios e aceitos, com papel, endereço e tema.
- **Dependências:** S01, S03.
- **Source IDs:** `PRD:` PRD-JRN-01. `SPEC:` SPEC-RF-04, SPEC-RN-02, 22, SPEC-API-36, 37, SPEC-DAD-01, 04, §8.3 `EventoResposta`.
- **Acceptance Criteria:**
  - [ ] `GET /eventos` inclui vínculo `ACEITO`, sem duplicar, com a paginação e ordenação atuais
  - [ ] Pendente e revogado não aparecem
  - [ ] Itens têm `enderecoSite` e `papelNoEvento`; `EventoResposta` tem também `temaSite` (`PADRAO`)
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** `[EV]\dominio\Evento.java`; `[EV]\aplicacao\servico\ServicoEvento.java`; porta, repositório e adaptador de evento (S04); `[EV]\adaptador\entrada\web\dto\mapeador\MapeadorEvento.java`, `dto\resposta\EventoResposta.java`, `EventoResumoResposta.java`.

### S06 - Convidar e listar equipe

- **Objetivo:** o principal cria convite e consulta a equipe (envio do e-mail na S07).
- **Dependências:** S02, S04.
- **Source IDs:** `PRD:` PRD-ESC-01, 02, 19, PRD-JRN-01. `SPEC:` SPEC-RF-01, 05, 06, SPEC-RN-04 a 06, 08, SPEC-API-01, 02, SPEC-DEC-03, SPEC-DAD-06, 11, SPEC-SEG-05, 11, SPEC-ERR-05, SPEC-RNF-03, §8.3 `Convite`.
- **Acceptance Criteria:**
  - [ ] `201 Convite`; e-mail minúsculo; 32 bytes `SecureRandom`, gravado só o SHA-256; prazo de 7 dias
  - [ ] `409 CONVITE_JA_ATIVO` (inclusive em corrida), `CONVITE_PROPRIO_EMAIL`, `EVENTO_ENCERRADO`
  - [ ] Convite `EXPIRADO` ou `REVOGADO` é reutilizado, com datas novas e `aceitoEm`, `revogadoEm` e usuário limpos; sem limite de convites
  - [ ] Lista por `convidadoEm` desc, com `enviadoEm` e `aceitoEm`; `EXPIRADO` derivado por prazo ou evento encerrado; convidado `403`, não membro `404`
  - [ ] Auditoria `CONVIDADO`; evento de aplicação publicado; token fora de log e resposta
- **Validações:** C1–C4; SPEC-TST-01 (parte), com `Clock`.
- **Arquivos candidatos:** novo recurso de equipe e auditoria; entidade de convite (S03); `[UT]\contrato\PortaIdentidadeUsuario.java` (+`email`); `[AU]\adaptador\saida\identidade\AdaptadorIdentidadeUsuarioAutenticacao.java`; `ServicoChecklistPublicacaoTest.java` (construtor do record).

### S07 - E-mail de convite

- **Objetivo:** enviar o link após o commit, sem desfazer o convite em caso de falha.
- **Dependências:** S06.
- **Source IDs:** `PRD:` PRD-ESC-01, PRD-DEP-02. `SPEC:` SPEC-RF-01, SPEC-DEC-01, 08, 11, SPEC-SEG-06, 11, SPEC-ERR-14, §12.
- **Acceptance Criteria:**
  - [ ] `PortaNotificacaoEmail` síncrona, propagando inclusive `MailException`
  - [ ] Ouvinte `@Async` + `AFTER_COMMIT` no `modulo-evento`
  - [ ] Link `{app.email.base-url}/convite#token=...`; valores com `HtmlUtils.htmlEscape`
  - [ ] Falha mantém o convite e o `enviadoEm`, com log `email_convite_falhou`; sucesso registra `convite_enviado`
  - [ ] Sem e-mail ou token em log novo nem no MDC pelo adaptador novo; logging existente intocado
- **Validações:** C1–C4; IT com a porta simulada; unitário do modelo.
- **Arquivos candidatos:** `[UT]\contrato` (porta nova); `[AU]\adaptador\saida\email` (adaptador novo, `ModelosEmail.java`); `modulo-autenticacao\src\main\resources\templates\email` (modelo novo); ouvinte novo em `[EV]`; `modulo-autenticacao\src\test\java\com\econference\autenticacao\adaptador\saida\email\ModelosEmailTest.java`.

### S08 - Reenviar e revogar

- **Objetivo:** o principal renova ou encerra um acesso.
- **Dependências:** S07.
- **Source IDs:** `PRD:` PRD-ESC-02, PRD-JRN-02. `SPEC:` SPEC-RF-05, 06, SPEC-RN-03, 04, 06, 08, 09, SPEC-API-03, 04, SPEC-ERR-05, SPEC-TST-01.
- **Acceptance Criteria:**
  - [ ] Reenvio de `PENDENTE` ou `EXPIRADO` (evento não encerrado): token e prazo novos, `enviadoEm` atual, hash antigo some, e-mail, auditoria `REENVIADO`
  - [ ] Revogar `PENDENTE`, `ACEITO` ou `EXPIRADO`, inclusive em encerrado; auditoria e log `convite_revogado`
  - [ ] `409 CONVITE_SITUACAO_INVALIDA`; reenvio em encerrado `409 EVENTO_ENCERRADO`
  - [ ] Revogado recebe `404` na requisição seguinte; a conta não muda
  - [ ] O que o convidado criou permanece
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador, serviço e entidade de equipe (S06).

### S09 - Consultar convite

- **Objetivo:** informar publicamente a situação de um convite válido.
- **Dependências:** S02, S06.
- **Source IDs:** `PRD:` PRD-JRN-01, PRD-ESC-19. `SPEC:` SPEC-RF-02, SPEC-RN-06, 07, SPEC-API-05, SPEC-DEC-01, 03, 11, SPEC-SEG-01, 03, SPEC-ERR-03, SPEC-RSK-05.
- **Acceptance Criteria:**
  - [ ] `200 { nomeEvento, email, situacao, expiraEm, possuiConta }`, com `possuiConta` sem diferenciar maiúsculas
  - [ ] Desconhecido, revogado, expirado ou substituído, e pendente de evento encerrado: `400 CONVITE_INVALIDO`
  - [ ] Público, token só no corpo; sem CSRF `403`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** novo controlador e serviço de convites; `[UT]\contrato` (`PortaContaConvidado`, nova); adaptador novo em `[AU]\adaptador\saida\identidade`; `[AU]\adaptador\saida\persistencia\RepositorioUsuarioJpa.java`; `[AU]\configuracao\ConfiguracaoSeguranca.java`.

### S10 - Ativar conta pelo convite

- **Objetivo:** convidado sem conta ativa o acesso e recebe sessão.
- **Dependências:** S05, S09.
- **Source IDs:** `PRD:` PRD-ESC-01, 19, PRD-JRN-01. `SPEC:` SPEC-RF-02, 06, SPEC-RN-06, SPEC-DEC-06, 14, SPEC-API-06, SPEC-ERR-03, 05, 06, SPEC-RSK-04, 05.
- **Acceptance Criteria:**
  - [ ] Conta `PARTICIPANTE`, verificada, e-mail minúsculo; nomes 2–50; senha 8–100 e ≤72 bytes
  - [ ] Conta, aceite, auditoria `ACEITO` e sessão na mesma transação; cookie após o commit; `201`
  - [ ] `409 EMAIL_JA_CADASTRADO` (qualquer caixa) e `CONVITE_JA_ACEITO`; `400 CONVITE_INVALIDO`
  - [ ] O evento aparece em `GET /eventos`; log `convite_aceito`
  - [ ] Evento encerrado, manual ou automaticamente: `400 CONVITE_INVALIDO`, sem criar conta; evento carregado com lock
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço de convites; `PortaContaConvidado` e adaptador; `ConfiguracaoSeguranca.java`. Referências: `ControladorCriacaoRapida.java`, `[AU]\adaptador\saida\identidade\AdaptadorEmissaoSessao.java`.

### S11 - Aceitar convite logado

- **Objetivo:** quem já tem conta aceita o convite do próprio e-mail.
- **Dependências:** S05, S09.
- **Source IDs:** `PRD:` PRD-ESC-01, 19. `SPEC:` SPEC-RF-03, 06, SPEC-RN-02, 06, 07, SPEC-API-07, SPEC-DEC-06, SPEC-ERR-03 a 05, SPEC-TST-14.
- **Acceptance Criteria:**
  - [ ] Mesmo e-mail (sem diferenciar caixa): `200 { eventoId, nomeEvento }`, auditoria e log
  - [ ] Outra conta: `403 CONVITE_OUTRO_EMAIL`, convite segue `PENDENTE`
  - [ ] Participante ganha acesso só a este evento, sem papel `ORGANIZADOR`
  - [ ] `409 CONVITE_JA_ACEITO`; `400 CONVITE_INVALIDO`, inclusive pendente de evento encerrado
  - [ ] Em PostgreSQL, aceite concorrente com encerramento não deixa vínculo aceito após encerrar
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço de convites.

### S12 - Período no rascunho

- **Objetivo:** consultar e substituir início, término e prorrogação; evento publicado sem período grava uma única vez.
- **Dependências:** S02, S04.
- **Source IDs:** `PRD:` PRD-ESC-03, 18, 19, PRD-JRN-03, PRD-RNF-01. `SPEC:` SPEC-RF-07, 25, SPEC-RN-10 a 12, 31 a 33, SPEC-API-08, 09, SPEC-DEC-16, SPEC-RNF-01, SPEC-ERR-07, 08, 18, 19, SPEC-TST-14, §8.3 `Periodo`.
- **Acceptance Criteria:**
  - [ ] `GET` devolve `encerramentoEfetivo`; `PUT` substitui tudo, em `RASCUNHO`
  - [ ] `PUBLICADO` sem período: `PUT` aceito uma vez, com `inicio` e `termino` obrigatórios; depois `409 EVENTO_PUBLICADO_IMUTAVEL`; duas gravações simultâneas, só uma vence
  - [ ] `termino` exige `inicio`, `prorrogacao` exige `termino`; ordem estrita; fim `<=` início do evento
  - [ ] Algum campo informado e evento sem data de início: `409 EVENTO_SEM_DATA_INICIO`
  - [ ] Prorrogação não futura: `400 PRORROGACAO_NO_PASSADO`
  - [ ] `400 PERIODO_INVALIDO` com `detalhes` por campo; `409 EVENTO_ENCERRADO`
  - [ ] Instantes em UTC (fronteira de SPEC-RNF-01); convidado pode operar
- **Validações:** C1–C4; unitário das fronteiras e IT (SPEC-TST-03).
- **Arquivos candidatos:** `Evento.java`; recurso novo de período; `[EVT]\dominio` (teste novo).

### S13 - Prorrogação

- **Objetivo:** incluir ou adiar a prorrogação, inclusive em publicado.
- **Dependências:** S12.
- **Source IDs:** `PRD:` PRD-ESC-04, 19. `SPEC:` SPEC-RF-07, SPEC-RN-10 a 12, 32, 33, SPEC-API-10, SPEC-ERR-07, 18, 19.
- **Acceptance Criteria:**
  - [ ] Vale em `RASCUNHO` e `PUBLICADO`; posterior ao término e `<=` início do evento
  - [ ] Publicado: valor menor que o atual dá `409 PRORROGACAO_ANTECIPADA`; não há remoção
  - [ ] Valor não futuro: `400 PRORROGACAO_NO_PASSADO` (checado antes da antecipação)
  - [ ] Sem término gravado: `400 PERIODO_INVALIDO`; evento sem data de início: `409 EVENTO_SEM_DATA_INICIO`
  - [ ] Encerrado: `409 EVENTO_ENCERRADO`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** recurso de período (S12); `Evento.java`.

### S14 - Modalidades após publicar

- **Objetivo:** criar, aumentar, desativar e reativar em publicado, expondo vagas ocupadas.
- **Dependências:** S04.
- **Source IDs:** `PRD:` PRD-ESC-05. `SPEC:` SPEC-RF-08, SPEC-RN-18, SPEC-DAD-03, SPEC-DEC-05 (mapeamento), SPEC-API-38, SPEC-ERR-08, SPEC-TST-04.
- **Acceptance Criteria:**
  - [ ] Em publicado, `ativa` muda nos dois sentidos e `quantidade` aumenta
  - [ ] Nome, tipo, preço, ordem e redução: `409 EVENTO_PUBLICADO_IMUTAVEL`; encerrado: `409 EVENTO_ENCERRADO`
  - [ ] `vagasOcupadas` na resposta, `insertable=false, updatable=false`, preservado após `PUT`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** `[EV]\dominio\ModalidadeInscricao.java`; `[EV]\adaptador\entrada\web\dto\resposta\ModalidadeResposta.java`; `dto\mapeador\MapeadorModalidade.java`; `[IT]\EventoControladorIT.java`.

### S15 - Endereço do site

- **Objetivo:** gravar o endereço no rascunho (ou uma única vez em publicado sem endereço) e consultar disponibilidade.
- **Dependências:** S02, S04, S05.
- **Source IDs:** `PRD:` PRD-ESC-06, 18, PRD-PRE-01. `SPEC:` SPEC-RF-09, 25, SPEC-RN-15 a 17, 31, SPEC-DEC-07, 16, SPEC-API-11, 12, SPEC-DAD-05, SPEC-ERR-08, 09, SPEC-TST-05, 14.
- **Acceptance Criteria:**
  - [ ] Trim e minúsculas antes de validar; formato de RN-15 (`400`); `null` limpa em rascunho
  - [ ] Reservado `409 ENDERECO_RESERVADO`; já publicado `409 ENDERECO_INDISPONIVEL`; rascunhos podem repetir
  - [ ] `PUBLICADO` sem endereço: grava e reserva na mesma transação (`INSERT` nativo), uma única vez; violação da PK `409 ENDERECO_INDISPONIVEL`
  - [ ] `PUBLICADO` com endereço, ou `null` em publicado: `409 EVENTO_PUBLICADO_IMUTAVEL`; encerrado `409 EVENTO_ENCERRADO`
  - [ ] Disponibilidade retorna `null`, `FORMATO_INVALIDO`, `RESERVADO` ou `EM_USO`; a reserva do próprio evento não conta
  - [ ] Lista de reservados exatamente a de RN-16, com `assets`
- **Validações:** C1–C4; unitário e IT.
- **Arquivos candidatos:** `Evento.java`; recurso novo de site; regra de endereço em `[EV]\dominio` (nova); `enderecos_publicados` (repositório novo).

### S16 - Sugestão de endereço

- **Objetivo:** sugerir endereço válido a partir do nome, sem gravar.
- **Dependências:** S15.
- **Source IDs:** `PRD:` PRD-ESC-06. `SPEC:` SPEC-RF-09, SPEC-API-13.
- **Acceptance Criteria:**
  - [ ] Sem acentos, minúsculas, hifenizado, ≤60; `-evento` se curto
  - [ ] Sufixo `-2`, `-3`… se reservado ou em uso; resultado atende RN-15
- **Validações:** C1–C4; unitário.
- **Arquivos candidatos:** serviço, controlador e regra da S15.

### S17 - Publicação com endereço e período

- **Objetivo:** checklist exige os dois itens e a publicação reserva o endereço.
- **Dependências:** S12, S15.
- **Source IDs:** `PRD:` PRD-ESC-15. `SPEC:` SPEC-RF-10, SPEC-RN-11, 13, 15, 17, SPEC-DEC-07, SPEC-DAD-05, SPEC-API-35, SPEC-ERR-09, SPEC-TST-03, 05.
- **Acceptance Criteria:**
  - [ ] Itens `ENDERECO_SITE` e `PERIODO_INSCRICAO`; formato da resposta inalterado; nenhum item de nome do organizador
  - [ ] Mudar datas no rascunho faz o checklist reprovar
  - [ ] Reserva pelo `INSERT` nativo da S15, na mesma transação (nunca `save`); violação da PK: `409 ENDERECO_INDISPONIVEL` e segue `RASCUNHO`
  - [ ] Duas publicações paralelas do mesmo endereço: um `200`, um `409`
  - [ ] Nenhum e-mail enviado aos demais
  - [ ] Testes existentes de publicação ajustados
- **Validações:** C1–C4.
- **Arquivos candidatos:** `ChecklistPublicacao.java`; `ServicoChecklistPublicacao.java`; repositório de reserva (S15); `[EVT]\dominio\ChecklistPublicacaoTest.java`; `ServicoChecklistPublicacaoTest.java`; `EventoControladorIT.java`.
- **Rollback:** reverter remove a exigência; reservas permanecem. Publicar em ambiente só junto com o front (SPEC §14).

### S18 - Imagens

- **Objetivo:** enviar imagem do evento e servi-la publicamente por UUID.
- **Dependências:** S02, S03.
- **Source IDs:** `PRD:` PRD-ESC-08. `SPEC:` SPEC-RF-14, SPEC-DEC-10, SPEC-API-29, 39, SPEC-DAD-10, SPEC-SEG-01, 07, SPEC-ERR-16.
- **Acceptance Criteria:**
  - [ ] PNG, JPEG ou WebP por magic bytes, ≤10 MB, nome UUID; `201 { id, url, tipoMidia, tamanho }`
  - [ ] Falso PNG: `400 IMAGEM_TIPO_INVALIDO`; 10,1 MB: `413 IMAGEM_TAMANHO_EXCEDIDO`; logo mantém `LOGO_TAMANHO_EXCEDIDO`
  - [ ] `GET /imagens/{id}` público em qualquer status, com `nosniff`; inexistente `404`
  - [ ] `app.site.imagens.diretorio` / `SITE_IMAGENS_DIRETORIO`, padrão `./armazenamento/imagens`
- **Validações:** C1–C4; IT, incluindo o `413` com servidor real se o MockMvc não reproduzir o limite multipart.
- **Arquivos candidatos:** recurso novo de imagens; `ManipuladorExcecoesGlobal.java`; `ConfiguracaoSeguranca.java`; `[RES]\application.yml` (só o bloco `app.site`); `modulo-aplicacao\src\test\resources\application-test.yml`. Referência: `ServicoArmazenamentoLogo.java`.

### S19 - Sanitizador

- **Objetivo:** reduzir HTML ao subconjunto permitido.
- **Dependências:** S00.
- **Source IDs:** `PRD:` PRD-RNF-02. `SPEC:` SPEC-DEC-09, SPEC-RNF-02, SPEC-SEG-06, SPEC-TST-07.
- **Acceptance Criteria:**
  - [ ] OWASP Java HTML Sanitizer com versão fixa, só no `modulo-evento`
  - [ ] Tags, atributos e protocolos exatamente os de SPEC-DEC-09
  - [ ] Corpus de RNF-02 eliminado; `img` externa ou de outro evento removida
- **Validações:** C1, C2 (unitário novo), C4.
- **Arquivos candidatos:** `modulo-evento\pom.xml`; componente novo em `[EV]\aplicacao\servico`; teste novo em `[EVT]\aplicacao\servico`.
- **Rollback:** remover componente e dependência.

### S20 - CRUD de notícias

- **Objetivo:** organizadores mantêm notícias em rascunho.
- **Dependências:** S18, S19.
- **Source IDs:** `PRD:` PRD-ESC-08, 19, PRD-RNF-09. `SPEC:` SPEC-RF-12, SPEC-RN-19, 34, SPEC-API-14 a 18, SPEC-DAD-08, SPEC-RNF-07, SPEC-DEC-15, §8.3 `NoticiaResumo`, `Noticia`.
- **Acceptance Criteria:**
  - [ ] Criar só com `titulo` e `conteudo` gera `RASCUNHO` sanitizado
  - [ ] Título 1–200; conteúdo ≤100.000 medido após sanitizar; excesso, vazio após sanitizar ou capa de outro evento: `400`; nunca `500` por estouro
  - [ ] `PUT` com `capaImagemId` nulo ou omitido mantém a capa; outro ID a troca
  - [ ] Lista paginada por `criadoEm` desc; `PUT` mantém a situação; `DELETE` `204`
  - [ ] Funciona em evento encerrado; busca sempre com `evento_id`; não membro `404`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** novo recurso de notícias.

### S21 - Publicar notícias

- **Objetivo:** publicar e despublicar.
- **Dependências:** S20.
- **Source IDs:** `PRD:` PRD-ESC-08, PRD-MET-01. `SPEC:` SPEC-RF-12, SPEC-RN-19, SPEC-API-19, 20, §12.
- **Acceptance Criteria:**
  - [ ] Ambas idempotentes, inclusive em encerrado
  - [ ] Log `noticia_publicada` com `eventoId`
  - [ ] Republicar mantém o `publicadaEm` da primeira publicação
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador, serviço e entidade de notícia.

### S22 - CRUD de páginas

- **Objetivo:** organizadores mantêm páginas com endereço e ordem.
- **Dependências:** S18, S19.
- **Source IDs:** `PRD:` PRD-ESC-08, 19. `SPEC:` SPEC-RF-13, SPEC-RN-19, 20, 34, SPEC-API-21 a 25, SPEC-DAD-09, SPEC-DEC-15, SPEC-ERR-10, SPEC-RNF-07.
- **Acceptance Criteria:**
  - [ ] Criar só com título e conteúdo: `RASCUNHO`, endereço do título (sufixo se repetido ou reservado; `pagina` se não sobrar caractere válido), ordem no fim
  - [ ] Endereço informado: normalizado, 1–60, `a-z`, `0-9` e hífen sem pontas ou repetição (`400`); `409 ENDERECO_PAGINA_EM_USO`/`ENDERECO_PAGINA_RESERVADO`; `ordem` ≥0
  - [ ] `PUT` sem `endereco`, `ordem` ou `capaImagemId` mantém; lista por `ordem`, `criadoEm`
  - [ ] Mesmas regras de sanitização, limite, capa, encerrado e acesso da S20
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** novo recurso de páginas.

### S23 - Publicar e ordenar páginas

- **Objetivo:** controlar visibilidade e ordem do menu.
- **Dependências:** S22.
- **Source IDs:** `PRD:` PRD-ESC-08, PRD-MET-01. `SPEC:` SPEC-RF-13, SPEC-API-26 a 28, §12.
- **Acceptance Criteria:**
  - [ ] Publicar e despublicar retornam `200 Pagina`; log `pagina_publicada`
  - [ ] Ordem exige todos os IDs do evento, sem repetição; senão `400`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador, serviço e repositório de páginas.

### S24 - Exclusão de rascunho

- **Objetivo:** excluir rascunho vencido sem deixar arquivos.
- **Dependências:** S18.
- **Source IDs:** `PRD:` PRD-ESC-08. `SPEC:` SPEC-RF-23, SPEC-DAD-11, SPEC-TST-12.
- **Acceptance Criteria:**
  - [ ] Convites, notícias, páginas e imagens removidos por cascata; arquivos de imagem e logo apagados
  - [ ] Auditoria permanece
- **Validações:** C1–C4; IT (semear por SQL).
- **Arquivos candidatos:** `[EV]\aplicacao\servico\ServicoAdministracaoRascunhos.java`; armazenamento de imagens (S18); `[IT]`.

### S25 - Site público: início

- **Objetivo:** visitante vê o evento, o menu e a situação das inscrições.
- **Dependências:** S12, S17, S23.
- **Source IDs:** `PRD:` PRD-ESC-07, PRD-PER-04. `SPEC:` SPEC-RF-11, SPEC-RN-14, 21, 22, SPEC-API-30, SPEC-DEC-11, SPEC-SEG-01, 10, SPEC-ERR-17, §8.3 `Site`, `inscricao.situacao`.
- **Acceptance Criteria:**
  - [ ] Endereço sem diferenciar caixa; publicado e encerrado `200`; rascunho ou desconhecido `404`
  - [ ] Cinco situações de inscrição, com `Clock`; sem período, `NAO_CONFIGURADAS`
  - [ ] Só páginas `PUBLICADA` no menu; nada de equipe ou inscritos
- **Validações:** C1–C4; IT (SPEC-TST-06).
- **Arquivos candidatos:** recurso novo de site público; `ConfiguracaoSeguranca.java`.

### S26 - Notícias e páginas públicas

- **Objetivo:** ler o conteúdo publicado.
- **Dependências:** S21, S25.
- **Source IDs:** `PRD:` PRD-ESC-07, 08. `SPEC:` SPEC-RF-12, 13, SPEC-RN-19, SPEC-API-40 a 42, SPEC-ERR-17.
- **Acceptance Criteria:**
  - [ ] Notícias paginadas por `publicadaEm` desc, só `PUBLICADA`
  - [ ] Rascunho, outro evento ou site não publicado: `404`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço públicos (S25); repositórios de notícias e páginas.

### S27 - Modalidades públicas

- **Objetivo:** listar modalidades ativas com disponibilidade.
- **Dependências:** S14, S25.
- **Source IDs:** `PRD:` PRD-ESC-10. `SPEC:` SPEC-RF-16, SPEC-API-43.
- **Acceptance Criteria:**
  - [ ] Só ativas, por `ordem`, com `id`, `nome`, `tipo`, `preco`, `disponibilidade`
  - [ ] Apenas `DISPONIVEL`/`ESGOTADA`, sem quantidade restante
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço públicos (S25).

### S28 - Prévia

- **Objetivo:** organizadores veem o site em qualquer status.
- **Dependências:** S26, S27.
- **Source IDs:** `PRD:` PRD-ESC-09. `SPEC:` SPEC-RF-15, SPEC-RN-19, SPEC-API-44 a 48, SPEC-SEG-02.
- **Acceptance Criteria:**
  - [ ] Mesmos formatos de API-30 e 40 a 43; `enderecoSite` pode ser `null`
  - [ ] Só organizadores (não membro `404`); nenhum `POST`
  - [ ] Só conteúdo `PUBLICADA`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador novo de prévia, reusando os serviços da S25 a S27.

### S29 - Inscrição confirmada

- **Objetivo:** inscrever sem login, sem exceder vagas.
- **Dependências:** S14, S25.
- **Source IDs:** `PRD:` PRD-ESC-10, 11, 16, PRD-RNF-04, 06. `SPEC:` SPEC-RF-17, SPEC-RN-14, 23 a 26, SPEC-DEC-04, 05, 11, 15, SPEC-API-31, SPEC-DAD-07, SPEC-SEG-01, 05, 09, SPEC-ERR-11, SPEC-RNF-03, 04, 06, SPEC-TST-08, §8.3 `InscricaoCriada`.
- **Acceptance Criteria:**
  - [ ] `201` sem token; `CONFIRMADA`, `cobrado=false`, `valor` se paga; nomes 2–50 sem controle
  - [ ] `aceitePrivacidade` `false`: `400`; grava data e versão (`provisoria-1`, configurável), não grava IP
  - [ ] Passos de SPEC-DEC-05; `409 INSCRICOES_NAO_ABERTAS` (também sem período), `INSCRICOES_ENCERRADAS`, `MODALIDADE_INDISPONIVEL`, `MODALIDADE_ESGOTADA`
  - [ ] Duplicado: `409 EMAIL_JA_INSCRITO` como resultado, sem exceção na transação; violação da `UNIQUE` desfaz o incremento; mesmo e-mail vale em outro evento
  - [ ] Período e existência de vaga no evento são checados antes do e-mail inscrito; o e-mail inscrito é checado antes da modalidade escolhida
  - [ ] Semente + HMAC-SHA256; só hash e semente no banco; segredo com padrão fictício só em `application-local.yml`; nos demais perfis a aplicação não sobe sem ele
  - [ ] 20 simultâneas, 1 vaga, PostgreSQL: um `201`, 19 esgotada, `vagas_ocupadas=1`; concorrência com encerramento e desativação correta
  - [ ] Log `inscricao_confirmada` após commit; evento de aplicação publicado
- **Validações:** C1–C4.
- **Arquivos candidatos:** novo recurso de inscrição; `ConfiguracaoSeguranca.java`; `[RES]\application.yml`, `application-local.yml`; `application-test.yml`.
- **Rollback:** reverter fecha a inscrição; dados permanecem.

### S30 - E-mail de inscrição

- **Objetivo:** enviar o link de acompanhamento e registrar o resultado.
- **Dependências:** S07, S29.
- **Source IDs:** `PRD:` PRD-ESC-11, 13, PRD-MET-03. `SPEC:` SPEC-RF-19, SPEC-RN-26, 27, SPEC-DEC-04, 08, 11, SPEC-SEG-05, 06, SPEC-RNF-01, SPEC-ERR-14, SPEC-TST-10, §12.
- **Acceptance Criteria:**
  - [ ] Envio só após commit; link `/inscricao#token=...` sobre `app.email.base-url`
  - [ ] Modalidade paga informa que não houve cobrança; datas em São Paulo; nome escapado
  - [ ] Sucesso grava `email_enviado_em` e `email_inscricao_enviado`; falha mantém a inscrição e registra `email_inscricao_falhou`
  - [ ] Nenhum token nem e-mail em log novo
- **Validações:** C1–C4; IT com porta simulada.
- **Arquivos candidatos:** porta, adaptador, `ModelosEmail.java` e ouvinte da S07; modelo HTML novo; serviço de inscrição.

### S31 - E-mail repetido

- **Objetivo:** repetir a inscrição reenvia o mesmo link.
- **Dependências:** S30.
- **Source IDs:** `PRD:` PRD-ESC-12, PRD-RSK-05, 06. `SPEC:` SPEC-RF-18, SPEC-RN-24, SPEC-DEC-04, 08, SPEC-SEG-12, SPEC-ERR-12, SPEC-TST-09.
- **Acceptance Criteria:**
  - [ ] `409 EMAIL_JA_INSCRITO` (mensagem de §8.3), link idêntico, sem linha nem vaga nova, em qualquer caixa
  - [ ] Corrida do mesmo e-mail na última vaga responde já inscrito, não esgotada
  - [ ] Não reenvia com inscrições fechadas, evento encerrado ou evento sem nenhuma vaga; sem limite próprio de reenvio
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** serviço de inscrição e ouvinte.

### S32 - Limite por IP

- **Objetivo:** bloquear a 101ª tentativa em uma hora.
- **Dependências:** S31.
- **Source IDs:** `PRD:` PRD-RNF-05. `SPEC:` SPEC-RN-29, SPEC-DEC-12, SPEC-SEG-04, SPEC-RNF-05, SPEC-ERR-13, SPEC-RSK-01.
- **Acceptance Criteria:**
  - [ ] Chave `inscricao:{getRemoteAddr}`; verificar-e-registrar atômico
  - [ ] Conta criadas, reenvios e recusadas (inclusive por validação de campo); JSON ou UUID malformado não conta
  - [ ] Sem limite por destinatário
  - [ ] `429 LIMITE_TENTATIVAS_EXCEDIDO` + `Retry-After`, também em paralelo; log `WARN`
  - [ ] `X-Forwarded-For` não é confiado; `criacao-rapida` sem regressão
- **Validações:** C1–C4; unitário e IT.
- **Arquivos candidatos:** `[UT]\limite\ServicoLimiteTaxa.java`; `modulo-utilitario\src\test\java\com\econference\utilitario\limite\ServicoLimiteTaxaTest.java`; controlador de inscrição.

### S33 - Consulta da inscrição

- **Objetivo:** mostrar uma inscrição pelo token.
- **Dependências:** S29.
- **Source IDs:** `PRD:` PRD-ESC-13, PRD-JRN-06, PRD-RSK-07. `SPEC:` SPEC-RF-20, SPEC-RN-28, SPEC-API-32, SPEC-DEC-11, SPEC-SEG-01, 05, 10, SPEC-ERR-15, §8.3 `InscricaoDetalhe`.
- **Acceptance Criteria:**
  - [ ] Token no corpo, público, com CSRF; devolve só aquela inscrição
  - [ ] Desconhecido: `404 NAO_ENCONTRADO`; token fora de URL e log
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço de inscrição; `ConfiguracaoSeguranca.java`.

### S34 - Lista de inscritos

- **Objetivo:** organizadores veem os inscritos.
- **Dependências:** S29.
- **Source IDs:** `PRD:` PRD-ESC-14, PRD-JRN-07, PRD-RNF-06. `SPEC:` SPEC-RF-21, SPEC-API-33, SPEC-SEG-02, 10, §8.3 `Inscrito`.
- **Acceptance Criteria:**
  - [ ] Paginada (máx. 50), `inscritoEm` desc
  - [ ] Principal e convidado veem; não membro `404`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** recurso novo de inscritos; repositório de inscrição.

### S35 - CSV

- **Objetivo:** baixar todos os inscritos com segurança.
- **Dependências:** S34.
- **Source IDs:** `PRD:` PRD-ESC-14. `SPEC:` SPEC-RF-22, SPEC-API-34, SPEC-DEC-15, SPEC-SEG-08, 10, SPEC-RNF-01, SPEC-TST-11, 13.
- **Acceptance Criteria:**
  - [ ] BOM, `;`, CRLF, aspas; colunas, ordem, data e nome do arquivo conforme API-34
  - [ ] Fórmulas neutralizadas conforme SPEC-DEC-15; sem inscritos, só cabeçalho
  - [ ] CORS expõe `Content-Disposition` nos dois pontos, mantendo `Retry-After`
  - [ ] Não membro `404`
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** controlador e serviço da S34; `ConfiguracaoSeguranca.java`; `[UT]\configuracao\ConfiguracaoCors.java`.

### S37 - Nome e sobrenome na criação rápida

- **Objetivo:** exigir e gravar nome e sobrenome do organizador em `POST /eventos/criacao-rapida`.
- **Dependências:** S00. Executar antes da S36.
- **Source IDs:** `PRD:` PRD-ESC-17, §10.1. `SPEC:` SPEC-RF-24, SPEC-RN-30, SPEC-API-49, SPEC-TST-15.
- **Acceptance Criteria:**
  - [ ] `primeiroNome` e `sobrenome` obrigatórios, 2–50 (mesma validação de `RequisicaoRegistro`)
  - [ ] Ausente, vazio ou fora do tamanho: `400 ERRO_VALIDACAO` com o campo em `detalhes`, sem conta nem evento
  - [ ] `201` grava os dois na conta e os devolve em `usuario`; cookie, limite de 10/h e `409 EMAIL_JA_CADASTRADO` inalterados
  - [ ] Checklist e publicação inalterados (sem `NOME_ORGANIZADOR`); contas antigas sem nome não são alteradas
  - [ ] Testes existentes de criação rápida enviam os campos novos; coleção Postman atualizada
- **Validações:** C1–C4; IT.
- **Arquivos candidatos:** `[UT]\contrato\PortaCriacaoContaOrganizador.java`; `[AU]\adaptador\saida\identidade\AdaptadorCriacaoContaOrganizador.java`; `[EV]\adaptador\entrada\web\ControladorCriacaoRapida.java`, `dto\requisicao\RequisicaoCriacaoRapida.java`; `[EV]\aplicacao\porta\entrada\CasoUsoCriacaoRapida.java`; `[EV]\aplicacao\servico\ServicoCriacaoRapida.java`; `[IT]\CriacaoRapidaControladorIT.java`; `docs\postman\econference.postman_collection.json`.
- **Rollback:** reverter o commit. Publicar em ambiente só junto com o front (SPEC §14).

### S38 - Design do site do evento

- **Objetivo:** guardar cores, banner com foco e seções ligáveis do site público; expor `GET`/`PUT /eventos/{id}/site/design` e o campo `design` no site público.
- **Dependências:** S00, S12, S15. Executar antes da S36.
- **Source IDs:** `PRD:` PRD-ESC-18. `SPEC:` SPEC-RF-26, SPEC-RN-35, SPEC-API-50, SPEC-DAD-12, SPEC-TST-16.
- **Acceptance Criteria:**
  - [ ] Cores em `#RRGGBB` (validadas no domínio); padrão preenchido em todo rascunho
  - [ ] Banner de outro evento ou acima de 5 MB rejeitado com `400 ERRO_VALIDACAO`; foco 0–100
  - [ ] Edição permitida em rascunho e publicado; bloqueada em encerrado
  - [ ] `secoes` ausente assume as quatro seções ativas
  - [ ] Site público devolve `design` com URL do banner
- **Validações:** C1–C4; unitário (`DesignSiteTest`); IT (`SiteEventoIT`), que exige Testcontainers ou Docker.
- **Arquivos candidatos:** `V5__site_design.sql`; `[EV]\dominio\DesignSite.java`, `Evento.java`; `[EV]\aplicacao\servico\ServicoSiteEvento.java`; `[EV]\adaptador\entrada\web\ControladorSiteEvento.java`, `dto\mapeador\MapeadorDesignSite.java`, `MapeadorSitePublico.java`; `[IT]\SiteEventoIT.java`.
- **Rollback:** reverter o commit. A V5 só pode ser revertida por migration nova se já tiver sido aplicada.

### S39 - Campo template no design do site

- **Objetivo:** acrescentar `template` ao design do site, fixo em `MODERNO` por enquanto, preparando o contrato para múltiplos templates no futuro sem nova migração de estrutura.
- **Dependências:** S38 (design do site). Executar antes da S36.
- **Source IDs:** `SPEC:` SPEC-RF-27, SPEC-RN-36, SPEC-API-51, SPEC-DAD-13, SPEC-TST-17.
- **Acceptance Criteria:**
  - [ ] Nova coluna `design_template` (migration V6, não altera a V5 já aplicada)
  - [ ] `template` ausente no `PUT` assume `MODERNO`; presente e diferente (sem diferenciar maiúsculas) é recusado com `400 ERRO_VALIDACAO`
  - [ ] Todo evento novo nasce com `template = MODERNO`
  - [ ] `GET /eventos/{id}/site/design`, `PUT` e `GET /site/{endereco}` devolvem `template`
- **Validações:** C1–C4; unitário (`DesignSiteTest`); IT (`SiteEventoIT`), que exige Testcontainers ou Docker.
- **Arquivos candidatos:** `V6__site_design_template.sql`; `[EV]\dominio\DesignSite.java`; `[EV]\adaptador\entrada\web\dto\requisicao\RequisicaoDesignSite.java`, `dto\resposta\DesignSiteResposta.java`, `dto\mapeador\MapeadorDesignSite.java`; `[IT]\SiteEventoIT.java`.
- **Rollback:** reverter o commit. A V6 só pode ser revertida por migration nova se já tiver sido aplicada.

### S36 - Fechamento

- **Objetivo:** provar a regressão completa e documentar.
- **Dependências:** S01 a S35, S37.
- **Source IDs:** `PRD:` PRD-RNF-10, PRD-DEP-03, PRD-QA-01. `SPEC:` SPEC-RNF-08, SPEC-SEG-03, 11, SPEC-TST-02, 13, SPEC-RSK-10, 11, §12 a §15.
- **Acceptance Criteria:**
  - [ ] Matriz principal × convidado × revogado × estranho × admin em todas as rotas de gestão
  - [ ] Escrita pública sem CSRF `403`; contratos em português; logs novos sem e-mail, nome ou token (logging existente intocado, SPEC-RSK-11)
  - [ ] README, `docs-agents\`, `AGENTS.md` e Postman refletem rotas e variáveis novas
  - [ ] PRD-QA-01, SPEC-QA-09 e 19 listados como pendências antes do lançamento; política provisória (SPEC-RSK-10, PRD-DEP-03) registrada como risco aceito, sem bloquear
- **Validações:** C1–C4.
- **Arquivos candidatos:** `[IT]` (matriz, novo); `README.md`; `AGENTS.md`; `docs-agents\database.md`, `seguranca.md`, `configuração.md`, `testes.md`, `arquitetura.md`; `docs\postman\econference.postman_collection.json`.

## Smart Zone

- Um slice por janela nova, começando do zero.
- Carregar: `RULES.md`, `AGENTS.md`, até 2 documentos de `docs-agents\`, §2 e o bloco do slice neste plano (mais o cabeçalho "Vale para todos" da §4).
- SPEC: só os Source IDs (busca por ID). PRD: só os IDs citados. Nunca ler as fontes inteiras.
- Código: os arquivos candidatos e suas dependências diretas; busca dirigida antes de abrir. Arquivos grandes (`EventoControladorIT.java`): ler por trecho.
- Se precisar de mais de cerca de 12 arquivos de código, repetir tentativa sem progresso ou perder coerência: parar, registrar handoff e reabrir (`RULES.md` §11).
- Não delegar edição coordenada de muitos arquivos a subagente sem checkpoint de build (`RULES.md` §10).

## Condições de parada

Parar e perguntar a um humano quando:

1. A aprovação do plano, do PRD ou da SPEC for revogada.
2. O slice exigiria alterar módulo, contrato ou dependência além do autorizado em SPEC-QA-18.
3. Surgir questão de produto não respondida pela SPEC ou pelo refinamento.
4. Fontes divergem entre si ou do código, ou falta ID ou informação.
5. É preciso dependência, contrato, CORS ou cookie além do previsto; excluir arquivos; editar `V1` ou uma `V2` já aplicada em ambiente real; recriar banco.
6. Um segredo precisaria ser escrito no repositório ou exibido.
7. Teste existente falha por motivo fora do slice, ou só passaria desabilitando teste, segurança ou Flyway.
8. Docker indisponível em slice que exige C3: registrar e não declarar concluído.

## Definition of Done

**Por slice**

- [ ] Gates e dependências do slice resolvidos
- [ ] Todos os Acceptance Criteria marcados, com evidência em `.harness\`
- [ ] C1, C2 e C3 passam; em mudança de runtime, C4 responde 200
- [ ] Diff restrito aos arquivos do slice; nenhum segredo; `RULES.md` §5.3 respeitado
- [ ] Documentação diretamente afetada atualizada
- [ ] Entrega lista arquivos, comandos, resultados, não validado e Source IDs (`caminho:linha`, `RULES.md` §4)

**Da entrega**

- [ ] S00 a S37 concluídos; tabelas 3.1 e 3.2 sem ID pendente
- [ ] SPEC-TST-01 a 15 com evidência
- [ ] Antes do lançamento: PRD-QA-01 (métricas e evidências), SPEC-QA-09 e SPEC-QA-19 tratadas; risco da política provisória (SPEC-RSK-10) registrado
- [ ] Back e front publicados juntos, com variáveis e diretório de imagens definidos (SPEC §14)
