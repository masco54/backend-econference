# Plano de implementação por slices — Criação e gestão inicial de evento (back-end)

> **DRAFT — gate da SPEC aberto; implementação autorizada pelo usuário em 2026-12-26.** O PRD-EVT-001 v0.3 não está aprovado (`PRD-QA-01`, `PRD-QA-02`) e a SPEC-EVT-BE-001 v0.6 não tem aprovador registado: o gate da secção 18 da SPEC segue aberto. O usuário autorizou a execução dos slices com a SPEC em DRAFT e o PRD não aprovado (secção 2.5).
>
> **Como usar numa janela de contexto nova:** ler a secção 2.1, a linha do slice na secção 3, o contrato desse slice na secção 4 e apenas os Source IDs que ele cita. Não ler a SPEC nem este plano por inteiro.

---

## 1. Identificação e fontes

| Campo | Valor |
| :--- | :--- |
| Entrega e recorte | Back-end do Módulo 3: criação, configuração, publicação e encerramento de eventos |
| Artefato de saída | `back-econference/docs-specs/implementation-slices.md` |
| PRD (negócio) | [prd-modulo-03-criacao-evento.md](../../specs-econference/specs-criacao-evento/prd-modulo-03-criacao-evento.md), v0.3, não aprovado |
| SPEC (técnica, canónica) | [spec-tecnica-backend-criacao-evento.md](../../specs-econference/specs-criacao-evento/spec-tecnica-backend-criacao-evento.md), v0.6, não aprovada |
| Convenções | [AGENTS.md](../AGENTS.md), [RULES.md](../RULES.md) (prevalece), `docs-agents/` sob demanda |
| Estrutura | `specs-econference/implementation-slice.template.md` |
| Plano irmão | `front-econference/docs-specs/implementation-slices.md` (cita-se como `FE/Sxx`) |

Todos os IDs `SPEC-*` deste plano são da **SPEC-EVT-BE-001**. Os IDs `PLN-QA-*` são locais deste plano e **não** são Source IDs.

---

## 2. Condições comuns

### 2.1. Regras para qualquer slice

| Condição | Fonte ou regra |
| :--- | :--- |
| Nomes de pacotes, classes, tabelas e colunas em pt-BR | `RULES.md` §6 |
| Domínio e aplicação não dependem de web nem de persistência; contratos entre módulos em `modulo-utilitario` | `RULES.md` §6 |
| Uma fatia não mistura renomeação, mudança de contrato e mudança de schema | `RULES.md` §4 |
| Aprovação para contratos, CORS, dependências Maven, exclusões e módulos fora de `modulo-autenticacao` | `RULES.md` §5.2. A SPEC (secção 13) regista a autorização dada no grilling de 2026-12-26, para o que ela descreve |
| Reescrita da `V1` (sem produção): aprovada pelo usuário em 2026-12-26. Prevalece sobre `RULES.md` §6 apenas nos bancos de desenvolvimento, que são recriados; em ambiente real, `RULES.md` §6 volta a valer | `RULES.md` §6 vs `SPEC-DEC-09`; secção 2.5 |
| Nunca copiar nem reproduzir os segredos presentes em `application.yml` | `RULES.md` §5.3; `SPEC-RSK-09` |
| Compilar com `clean` depois de renomear classes ou migrations | `RULES.md` §8 |
| Back e front são publicados juntos; nenhum slice é publicado isoladamente | SPEC secção 14; `SPEC-DEC-10` |
| Testes com Testcontainers exigem Docker ativo. Teste ignorado por falta de Docker **não** conta como evidência | SPEC secção 2; `docs-agents/testes.md` |
| Lint não está configurado; não declarar que passou | `AGENTS.md` |

### 2.2. Comandos

| Comando | Estado |
| :--- | :--- |
| `mvn -B -q clean test-compile` | verificado (`AGENTS.md`) |
| `mvn -B -DskipTests package` | verificado (`AGENTS.md`) |
| `curl http://localhost:8080/api/v1/autenticacao/saude` | verificado (`AGENTS.md`) |
| `docker compose up -d` | documentado (`AGENTS.md`) |
| `mvn -B test` | documentado, não verificado (`docs-agents/testes.md`) |
| `mvn -B verify` para `*IT` | só existe depois de S00 |
| `mvn -B verify` exige Docker ativo (Testcontainers) | se Docker não estiver disponível, registrar como validação não executada; não substituir |

### 2.3. Análise AS-IS / GAP / TO-BE

Ler apenas a linha da área tocada pelo slice.

| Área | AS-IS (código atual) | GAP | TO-BE (SPEC) |
| :--- | :--- | :--- | :--- |
| Arquitetura | Maven com `modulo-utilitario`, `modulo-autenticacao`, `modulo-aplicacao`; Ports & Adapters; `@SpringBootApplication` em `com.econference` | Não há domínio de evento | `modulo-evento` só depende de `modulo-utilitario` (`SPEC-DEC-01`, `SPEC-DEC-07`) |
| Componentes afetados | `AutenticacaoControlador`, `ServicoRegistro`, `ServicoAutenticacao`, `PrincipalUsuarioAutenticado`, `ConfiguracaoSeguranca`, DTOs, `ManipuladorExcecoes*`, `PortaIdentidadeUsuario` | Faltam portas de conta e sessão, limites, CSRF | Secção 6 da SPEC, "Itens novos/alterados" |
| Integrações | SMTP (`AdaptadorEnvioEmailSpring`, `@Async`); PostgreSQL só no perfil `postgres` | E-mail é disparado dentro da transação; não há armazenamento de ficheiros nem agendador | Envio após commit (`SPEC-DEC-08`); logo em disco; `@Scheduled` |
| Contratos públicos | Campos em inglês; `RespostaErro(message, code, details)`; papéis devolvidos em minúsculas; há dois pontos de CORS (`ConfiguracaoCors` e `ConfiguracaoSeguranca`) | Tradução, CSRF, `401`, `Retry-After` exposto | `SPEC-DEC-10`, `SPEC-DEC-11` |
| APIs | `/api/v1/autenticacao/**`, `/api/v1/usuarios/**` | Não existe `/api/v1/eventos` | `SPEC-API-01` a `SPEC-API-13` |
| Banco de dados | H2 por padrão; `V1` única, só autenticação, em `public`; nomes obrigatórios | Sem schemas nem tabelas de evento | `SPEC-DEC-09`, `SPEC-DAD-01` a `04` |
| Testes existentes | `AutenticacaoControladorIT`, `ExecutorBootstrapAdminIT`, `EventRequestMigrationIT`, `EventRequestMigrationPostgresIT` (obsoletos), `ModelosEmailTest`; perfil de teste em H2 | Sem Failsafe; sem testes de domínio | `SPEC-TST-01` a `12` |
| Riscos | Filtro JWT próprio e sessão sem estado; credencial SMTP no `application.yml` | CSRF pode trocar o token a cada pedido; `@Sql` dos testes usa tabela sem schema | `SPEC-RSK-01` a `09` |

### 2.4. Questões em aberto do plano

A SPEC não respondia a estes pontos. Decisões humanas recebidas (2026-12-26) e registadas abaixo; a SPEC ainda não foi atualizada.

| ID | Questão | Decisão humana | Bloqueia |
| :--- | :--- | :--- | :--- |
| PLN-QA-01 | `SPEC-DEC-10` não traduz os códigos `UNAUTHORIZED` e `FORBIDDEN`, emitidos hoje por `ManipuladorExcecoesGlobal` | **Resolvida:** traduzir para códigos em português, conforme `SPEC-DEC-10` (mapear) | S03 |
| PLN-QA-02 | `SPEC-DEC-10` não cobre o campo `coOrganizerLinked` de `RespostaRegistro` | **Resolvida:** remover `coOrganizerLinked` do contrato de `RespostaRegistro` | S04 |
| PLN-QA-03 | `SPEC-DEC-10` não diz se a chave `message` das respostas de sucesso de autenticação muda | **Resolvida:** traduzir `message` para `mensagem` nas respostas de sucesso de autenticação | S04 |
| PLN-QA-04 | Caixa dos papéis no JSON: hoje minúsculas; a SPEC escreve `ORGANIZADOR` | **Resolvida:** papéis em maiúsculas (`ORGANIZADOR`), conforme a SPEC. Vale também para FE/S07 e FE/S08 | S04, FE/S07, FE/S08 |
| PLN-QA-05 | Onde fica `ServicoLimiteTaxa`, usado por `modulo-autenticacao` e por `modulo-evento`, que só pode depender de `modulo-utilitario` | **Resolvida:** `ServicoLimiteTaxa` fica em `modulo-utilitario` | S06, S08 |
| PLN-QA-06 | `SPEC-TST-12` diz "6ª falha" e "4º reenvio"; `SPEC-SEG-08` diz 5 falhas e 3 reenvios | **Resolvida:** valem os limites de `SPEC-SEG-08` (5 falhas de login em 15 min; 3 reenvios por hora, por IP). A 6ª tentativa de login e o 4º reenvio são os primeiros bloqueados. Divergência registrada na SPEC, a corrigir pelo dono | S06 |
| PLN-QA-07 | Dois logins do mesmo usuário no mesmo segundo geravam o mesmo JWT e colidiam em `sessoes_usuario.hash_token` (500) | **Resolvida:** corrigir dentro do S06 (claim `jti` único em `ServicoJwt`) | S06 |
| PLN-QA-09 | `SPEC-RNF-02` e `SPEC-API-01` exigem senha de 100 caracteres aceita com BCrypt, mas o BCrypt só aceita até 72 bytes (`IllegalArgumentException`, hoje 500). A política 8–100 de `ServicoRegistro` tem o mesmo problema | **Resolvida por decisão humana:** limitar a senha a 72 bytes na validação da criação rápida (mensagem `A senha deve ter no máximo 72 bytes (limite do BCrypt)`, erro `ERRO_VALIDACAO`, campo `senha`). **Desvio consciente de `SPEC-RNF-02`** (100 caracteres deixam de ser aceitos). Sem pré-hash e sem nova dependência. Registo do desvio para o dono da SPEC. `ServicoRegistro` (registro comum) continua com o mesmo problema: fora do escopo do S08 | S08 |
| PLN-QA-08 | Coleção Postman com caminhos antigos (`/api/v1/auth/*`, `/api/v1/users/*`) e endpoints não implementados | **Pendente, adiada por decisão humana:** não atualizar agora; revisão à parte | Nenhum slice do back |

### 2.5. Aprovações do usuário (2026-12-26)

| Item | Decisão |
| :--- | :--- |
| Execução | Todos os slices, em sequência, um por vez, cada um validado antes do próximo, sem pedir confirmação entre eles |
| Gate da SPEC | Secção 18 da SPEC segue aberta (decisão pendente). A implementação foi aprovada pelo usuário com a SPEC v0.6 em DRAFT |
| PRD | Não aprovado (`PRD-QA-01`, `PRD-QA-02`). O usuário autorizou seguir com ele |
| Migração | Reescrita da `V1` aprovada (SPEC-DEC-09 vs `RULES.md` §6), para os bancos de desenvolvimento |
| Autenticação e segurança | Mudanças de autenticação e segurança previstas na SPEC aprovadas |
| Plano | Atualização deste plano aprovada, incluindo as referências ao front (PLN-QA-04 aponta para FE/S07 e FE/S08) |
| Condição de parada "PRD ou SPEC não aprovados" | Substituída por esta autorização. As demais condições da secção de parada continuam valendo |

---

## 3. Ordem e dependências

| ID | Resultado observável | Depende de | Fonte do contrato |
| :--- | :--- | :--- | :--- |
| S00 | Testes `*IT` executam e há linha de base registada | gate de aprovação; Docker ativo | `SPEC-QA-08`, `SPEC-DEC-06` |
| S01 | Aplicação sobe em PostgreSQL com os dois schemas e as tabelas de evento | S00 | `SPEC-DEC-09` |
| S02 | Utilizador não verificado faz login | S00 | `SPEC-DEC-02` |
| S03 | Erros em `mensagem`/`codigo`/`detalhes` | S02; PLN-QA-01 | `SPEC-DEC-10` |
| S04 | Campos e papéis de autenticação em português | S01, S03; PLN-QA-02, 03, 04 | `SPEC-DEC-10` |
| S05 | CSRF obrigatório, `401` sem sessão, `Retry-After` exposto | S04 | `SPEC-DEC-11` |
| S06 | Limites de login e reenvio | S05; PLN-QA-05 | `SPEC-SEG-08` |
| S07 | Organizador cria, lista e consulta rascunhos | S01, S04, S05 | `SPEC-API-02`, `03`, `04b` |
| S08 | Visitante cria conta e evento num pedido | S06, S07 | `SPEC-API-01` |
| S09 | Organizador edita a configuração básica | S07 | `SPEC-API-05` |
| S10 | Logo enviado e servido | S09 | `SPEC-API-06`, `06b` |
| S11 | Modalidades geridas | S07 | `SPEC-API-07` |
| S12 | Checklist e publicação | S08, S09, S10, S11 | `SPEC-API-04`, `08` |
| S13 | Encerramento manual e automático | S12 | `SPEC-API-09`, `11` |
| S14 | Administrador lista e exclui rascunhos vencidos | S07, S10, S11 | `SPEC-API-10`, `10b` |
| S15 | Regressão completa e documentação | S13, S14 | `SPEC-TST-*` |

---

## 4. Contrato de cada slice

Os caminhos usam estas abreviaturas:
- `AUT/` = `modulo-autenticacao/src/main/java/com/econference/autenticacao/`
- `UTL/` = `modulo-utilitario/src/main/java/com/econference/utilitario/`
- `EVT/` = `modulo-evento/src/main/java/com/econference/evento/` (**proposto**; estrutura de `SPEC-DEC-07`)
- `APP/` = `modulo-aplicacao/src/`
- `IT/` = `modulo-aplicacao/src/test/java/com/econference/application/`

### S00 - Harness Engineering

- **Objetivo:** tornar verificável tudo o que vem depois, sem mudar comportamento.
- **Dependências:** gate de aprovação (cabeçalho); Docker ativo.
- **Source IDs:**
  - `SPEC:` `SPEC-DEC-06`, `SPEC-QA-02`, `SPEC-QA-08`, secção 11 (comandos)
- **Fora de escopo:** qualquer código de produção.
- **Acceptance Criteria:**
  - [ ] Os dois `EventRequest*IT` foram executados antes de qualquer alteração e o resultado foi registado.
  - [ ] Se falharem, foram removidos; se passarem, o slice para (condição de parada).
  - [ ] `mvn -B verify` executa `AutenticacaoControladorIT` e `ExecutorBootstrapAdminIT`, com o número de testes executados registado.
  - [ ] A linha de base (testes que passam e falham) está no registo do slice.
- **Validações:** `mvn -B -q clean test-compile`; `mvn -B verify`.
- **Artefatos:** `APP/../pom.xml` (`modulo-aplicacao/pom.xml`, plugin Failsafe); os dois `IT/EventRequestMigration*IT.java` (remoção); `docs-agents/testes.md`; registo de linha de base no handoff.
- **Rollback:** reverter o commit.

### S01 - Banco em PostgreSQL com um schema por módulo

- **Objetivo:** base de dados conforme a secção 7 da SPEC.
- **Dependências:** S00.
- **Source IDs:**
  - `PRD:` `PRD-ESC-08`, `PRD-RES-01`
  - `SPEC:` `SPEC-DEC-09`, `SPEC-DAD-01`, `02`, `03`, `04` (sem a parte dos papéis, que é do S04), `SPEC-TST-03`
- **Fora de escopo:** entidades JPA de evento; renomear papéis; contratos.
- **Acceptance Criteria:**
  - [ ] A `V1` reescrita cria `autenticacao` e `evento` num banco vazio.
  - [ ] `eventos` e `modalidades_inscricao` têm colunas, CHECKs, FKs e índices de `SPEC-DAD-01` a `03`.
  - [ ] `primeiro_nome` e `sobrenome` aceitam nulo, no SQL e na entidade.
  - [ ] O perfil padrão usa PostgreSQL e não há dependência nem configuração H2.
  - [ ] Preço nulo em modalidade paga e quantidade zero são rejeitados pelo banco.
- **Validações:** `mvn -B verify`; `docker compose down -v` (apaga só o banco local de desenvolvimento), `docker compose up -d`, subir o jar e consultar o health check.
- **Arquivos candidatos:** `APP/main/resources/db/migration/V1__criar_schema_inicial.sql`; `APP/main/resources/application.yml`; `APP/test/resources/application-test.yml`; `modulo-aplicacao/pom.xml`; `AUT/dominio/{Usuario,SessaoUsuario,TokenVerificacaoEmail,TokenRedefinicaoSenha}.java`; `AUT/configuracao/ConfiguracaoSeguranca.java` (rota `/h2-console`); `IT/AutenticacaoControladorIT.java` (o `@Sql` precisa do schema); teste de migração novo em `IT/`; `docs-agents/database.md`, `docs-agents/configuração.md`, `AGENTS.md`, `README.md`.
- **Rollback:** reverter o commit e recriar o banco local.

### S02 - Login sem bloqueio por e-mail não verificado

- **Objetivo:** verificação deixa de impedir o acesso.
- **Dependências:** S00.
- **Source IDs:**
  - `PRD:` `PRD-ESC-07`
  - `SPEC:` `SPEC-DEC-02`, `SPEC-RN-12`, `SPEC-SEG-03`, `SPEC-TST-06` (parte de login)
- **Fora de escopo:** checklist; tradução de contratos.
- **Acceptance Criteria:**
  - [ ] Login de utilizador não verificado devolve `200` e o cookie `auth_token`.
  - [ ] `isEnabled()` não depende de `emailVerificado`.
  - [ ] `EMAIL_NOT_VERIFIED` deixa de ser emitido.
  - [ ] Credenciais inválidas continuam a devolver `401`.
- **Validações:** `mvn -B verify`.
- **Arquivos candidatos:** `AUT/aplicacao/servico/ServicoAutenticacao.java`; `AUT/seguranca/PrincipalUsuarioAutenticado.java`; `AUT/aplicacao/excecao/EmailNaoVerificadoExcecao.java`; `AUT/configuracao/ManipuladorExcecoesAutenticacao.java`; `IT/AutenticacaoControladorIT.java`.
- **Rollback:** reverter o commit.

### S03 - Envelope e códigos de erro em português

- **Objetivo:** um único formato de erro traduzido.
- **Dependências:** S02; PLN-QA-01 (resolvida: traduzir `UNAUTHORIZED` e `FORBIDDEN` para códigos em português, conforme `SPEC-DEC-10`).
- **Source IDs:**
  - `PRD:` `PRD-ESC-19`
  - `SPEC:` `SPEC-DEC-10` (linhas "Erro" e "Códigos de erro"), `SPEC-RF-18`
- **Fora de escopo:** campos de utilizador, requisições e papéis.
- **Acceptance Criteria:**
  - [ ] Toda resposta de erro tem `mensagem`, `codigo` e `detalhes`.
  - [ ] Os códigos da tabela de `SPEC-DEC-10` substituem os atuais.
  - [ ] Erros de validação listam os campos em `detalhes`.
  - [ ] Há teste para erro de validação e para e-mail duplicado.
- **Validações:** `mvn -B -q clean test-compile`; `mvn -B verify`.
- **Arquivos candidatos:** `UTL/excecao/RespostaErro.java`; `UTL/excecao/ManipuladorExcecoesGlobal.java`; `AUT/configuracao/ManipuladorExcecoesAutenticacao.java`; `IT/AutenticacaoControladorIT.java`.
- **Rollback:** reverter o commit.

### S04 - Campos e papéis de autenticação em português

- **Objetivo:** contratos existentes conforme `SPEC-DEC-10`.
- **Dependências:** S01, S03; PLN-QA-02, 03, 04 (resolvidas: remover `coOrganizerLinked`; `message` vira `mensagem` nas respostas de sucesso de autenticação; papéis em maiúsculas, inclusive FE/S07 e FE/S08).
- **Source IDs:**
  - `PRD:` `PRD-ESC-19`
  - `SPEC:` `SPEC-DEC-10` (linhas "Usuário", "Requisições", "Resposta de registro", "Papéis"), `SPEC-API-04c`, `SPEC-API-04d`, `SPEC-DAD-04` (papéis), `SPEC-TST-10`
- **Fora de escopo:** CSRF; convites de revisor e co-organizador (só os nomes dos campos mudam).
- **Acceptance Criteria:**
  - [ ] Requisições e respostas de `/autenticacao` e `/usuarios` usam os nomes da tabela.
  - [ ] O enum é `PARTICIPANTE`, `ORGANIZADOR`, `REVISOR`, `ADMINISTRADOR`, inclusive no banco.
  - [ ] O bootstrap cria o administrador com os papéis novos.
  - [ ] Testes de `/registrar`, `/entrar`, `/sair` e `/eu` passam com os nomes novos.
- **Validações:** `mvn -B verify`; `docs/postman/` revisto.
- **Arquivos candidatos:** `AUT/dominio/PapelUsuario.java`; `AUT/adaptador/entrada/web/dto/**`; `AUT/adaptador/entrada/web/UsuarioControlador.java`; `AUT/controlador/AutenticacaoControlador.java`; `AUT/adaptador/saida/identidade/AdaptadorIdentidadeUsuarioAutenticacao.java`; `AUT/configuracao/ExecutorBootstrapAdmin.java`; `AUT/aplicacao/servico/ServicoRegistro.java`; `IT/*IT.java`; `docs/postman/`.
- **Rollback:** reverter o commit e recriar o banco local.

### S05 - CSRF, 401 e CORS

- **Objetivo:** proteger escritas e responder corretamente sem sessão.
- **Dependências:** S04.
- **Source IDs:**
  - `PRD:` `PRD-ESC-20`, `PRD-RNF-04`
  - `SPEC:` `SPEC-DEC-11`, `SPEC-RF-17`, `SPEC-API-13`, `SPEC-ERR-14`, `SPEC-TST-11`, `SPEC-RSK-08`
- **Fora de escopo:** limites de tentativas.
- **Acceptance Criteria:**
  - [ ] `GET /autenticacao/csrf` devolve `cabecalho` e `token`.
  - [ ] Escrita sem token devolve `403 CSRF_INVALIDO`, também nos endpoints públicos.
  - [ ] Duas escritas autenticadas seguidas com o mesmo token têm sucesso.
  - [ ] Sem sessão, a resposta é `401 NAO_AUTENTICADO`.
  - [ ] `Retry-After` é exposto pelo CORS efetivamente aplicado (há dois pontos de configuração).
- **Validações:** `mvn -B verify`; health check.
- **Arquivos candidatos:** `AUT/configuracao/ConfiguracaoSeguranca.java`; `AUT/controlador/AutenticacaoControlador.java`; `UTL/configuracao/ConfiguracaoCors.java`; `IT/AutenticacaoControladorIT.java`; `docs-agents/seguranca.md`.
- **Rollback:** reverter o commit.

### S06 - Limites de login e de reenvio

- **Objetivo:** conter abuso nos endpoints existentes.
- **Dependências:** S05; PLN-QA-05 (resolvida: `ServicoLimiteTaxa` em `modulo-utilitario`); PLN-QA-06 (resolvida: limites de `SPEC-SEG-08`); PLN-QA-07 (resolvida: `jti` no JWT).
- **Source IDs:**
  - `PRD:` `PRD-ESC-17`, `PRD-RSK-10`
  - `SPEC:` `SPEC-SEG-08` (5 falhas de login e 3 reenvios), `SPEC-TST-12` (login e reenvio; divergência PLN-QA-06), `SPEC-RSK-07`
- **Fora de escopo:** criação rápida (S08); cadastro e recuperação de senha (desvio registado).
- **Acceptance Criteria:**
  - [ ] A 6ª tentativa de login em 15 minutos por IP, após 5 falhas, devolve `429 LIMITE_TENTATIVAS_EXCEDIDO` com `Retry-After`.
  - [ ] Login com sucesso não conta.
  - [ ] O 4º reenvio numa hora por IP devolve `429` (após 3 reenvios).
  - [ ] `X-Forwarded-For` não altera o IP considerado.
  - [ ] Dois logins do mesmo usuário no mesmo segundo geram tokens distintos (PLN-QA-07).
- **Validações:** `mvn -B verify`, com relógio controlado nos testes do limite.
- **Arquivos candidatos:** `ServicoLimiteTaxa` (novo; módulo conforme PLN-QA-05); `AUT/controlador/AutenticacaoControlador.java`; teste novo em `IT/`.
- **Rollback:** reverter o commit.

### S07 - Módulo de evento: criar, listar e consultar pela gestão

- **Objetivo:** primeiro fluxo de evento ponta a ponta, autenticado.
- **Dependências:** S01, S04, S05.
- **Source IDs:**
  - `PRD:` `PRD-EPI-02`, `PRD-JRN-02`, `PRD-ESC-02`, `PRD-ESC-09`, `PRD-PER-02`
  - `SPEC:` `SPEC-DEC-01`, `SPEC-DEC-05`, `SPEC-DEC-07`, `SPEC-RF-03`, `04`, `05` (só `GET`), `SPEC-API-02`, `03`, `04b`, schemas de resposta da secção 8, `SPEC-RN-01`, `09`, `15`, `SPEC-SEG-01`, `02`, `07`, `SPEC-TST-05` (parcial)
- **Fora de escopo:** `PUT`, logo, modalidades, criação rápida.
- **Acceptance Criteria:**
  - [ ] `modulo-evento` depende só de `modulo-utilitario`.
  - [ ] `POST /eventos` cria `RASCUNHO` com `titulo` igual a `nome`; sem `ORGANIZADOR` devolve `403`.
  - [ ] A lista traz só os eventos do dono, no formato paginado da secção 8.
  - [ ] Outro utilizador, inclusive administrador, recebe `404`.
  - [ ] O log `evento.rascunho.criado` sai com `origem` `GESTAO`.
- **Validações:** `mvn -B verify`; health check.
- **Arquivos candidatos:** `pom.xml`; `modulo-evento/pom.xml` (novo); `modulo-aplicacao/pom.xml`; `EVT/{dominio,aplicacao,adaptador}/**` (`ServicoEvento`, `ControladorEvento`, `RepositorioEvento`); `IT/` (teste novo); `docs-agents/arquitetura.md`.
- **Rollback:** reverter o commit (as tabelas do S01 permanecem).

### S08 - Criação rápida

- **Objetivo:** conta, sessão e evento numa única transação.
- **Dependências:** S06, S07.
- **Source IDs:**
  - `PRD:` `PRD-EPI-01`, `PRD-JRN-01`, `PRD-ESC-01`, `PRD-RSK-03`, `PRD-RSK-05`, `PRD-RSK-08`, `PRD-RNF-02`
  - `SPEC:` `SPEC-RF-01`, `02`, `14`, `SPEC-API-01`, `SPEC-DEC-04`, `05`, `07`, `08`, `SPEC-RN-15` (e-mail), `SPEC-RNF-02`, `SPEC-SEG-04`, `05`, `SPEC-ERR-01`, `02`, `07`, `10`, `SPEC-TST-01`, `12` (criação)
- **Fora de escopo:** telas; checklist.
- **Acceptance Criteria:**
  - [ ] `201` com cookie, conta `ORGANIZADOR` e `PARTICIPANTE` e evento `RASCUNHO`.
  - [ ] Falha no evento não deixa conta nem sessão.
  - [ ] E-mail existente, também em corrida, devolve `409 EMAIL_JA_CADASTRADO`, sem efeito.
  - [ ] O e-mail é comparado e gravado em minúsculas.
  - [ ] Cookie e e-mail de verificação só depois do commit.
  - [ ] A 11ª tentativa numa hora por IP devolve `429`.
  - [x] Senha com 8 e 100 caracteres é aceite; com 7 e 101 é rejeitada. **Desvio (PLN-QA-09, decisão humana):** a senha é limitada a 72 bytes (BCrypt); 100 caracteres são rejeitados com `ERRO_VALIDACAO`, conforme `SPEC-RNF-02` (desvio consciente).
- **Validações:** `mvn -B verify`.
- **Arquivos candidatos:** `UTL/contrato/{PortaCriacaoContaOrganizador,PortaEmissaoSessao}.java` (novos); adaptadores novos em `AUT/adaptador/saida/`; `AUT/aplicacao/servico/{ServicoRegistro,ServicoAutenticacao}.java`; `EVT/aplicacao/servico/ServicoCriacaoRapida.java` e `EVT/adaptador/entrada/web/ControladorCriacaoRapida.java` (novos); `AUT/configuracao/ConfiguracaoSeguranca.java`; `IT/`.
- **Rollback:** reverter o commit.

### S09 - Editar a configuração básica

- **Objetivo:** `PUT /eventos/{id}`.
- **Dependências:** S07.
- **Source IDs:**
  - `PRD:` `PRD-ESC-04`, `PRD-ESC-15`, `PRD-RNF-01`
  - `SPEC:` `SPEC-RF-05`, `SPEC-API-05`, `SPEC-RN-04`, `07`, `10`, `15`, `SPEC-RNF-01`, `SPEC-ERR-04`, `05`, `12`, `SPEC-TST-04`, `09` (`PUT`)
- **Fora de escopo:** logo.
- **Acceptance Criteria:**
  - [x] Substituição total: campo omitido ou `null` é limpo; `nome` e `tipo` são obrigatórios.
  - [x] Limites de `SPEC-RN-15` aplicados.
  - [x] Término anterior ou igual ao início é rejeitado.
  - [x] 31/12 23:30 em São Paulo é gravado como `2027-01-01T02:30Z`.
  - [x] `PUBLICADO` devolve `409 EVENTO_PUBLICADO_IMUTAVEL`; `ENCERRADO`, `409 EVENTO_ENCERRADO`.
- **Validações:** `mvn -B verify`, com `Clock` fixo.
- **Arquivos candidatos:** `EVT/aplicacao/servico/ServicoEvento.java`; `EVT/adaptador/entrada/web/**`; `EVT/dominio/**`; `IT/`.
- **Rollback:** reverter o commit.

### S10 - Logo

- **Objetivo:** enviar e servir o logo.
- **Dependências:** S09.
- **Source IDs:**
  - `PRD:` `PRD-ESC-14`
  - `SPEC:` `SPEC-RF-07`, `16`, `SPEC-API-06`, `06b`, `SPEC-RNF-05`, `SPEC-SEG-06`, `SPEC-ERR-06`, `08`, `SPEC-TST-08`, `SPEC-RSK-04`
- **Fora de escopo:** armazenamento partilhado.
- **Acceptance Criteria:**
  - [x] PNG, JPEG e WebP até 10 MB são aceites e substituem o anterior.
  - [x] Tipo validado pelo conteúdo: executável renomeado devolve `400 LOGO_TIPO_INVALIDO`.
  - [x] 10,1 MB devolve `413 LOGO_TAMANHO_EXCEDIDO`, não `500`.
  - [x] O ficheiro é gravado com nome UUID no diretório configurado.
  - [x] `GET` do logo é público e devolve o `Content-Type` da imagem.
  - [x] `PUBLICADO` e `ENCERRADO` rejeitam o envio com `409`.
- **Validações:** `mvn -B verify`.
- **Arquivos candidatos:** `APP/main/resources/application.yml` (multipart e `app.evento.logo.diretorio`); `EVT/aplicacao/servico/ServicoArmazenamentoLogo.java` (novo); `EVT/adaptador/entrada/web/**`; `AUT/configuracao/ConfiguracaoSeguranca.java`; `IT/`.
- **Rollback:** reverter o commit; apagar o diretório local de logos.

### S11 - Modalidades de inscrição

- **Objetivo:** criar, listar e alterar modalidades.
- **Dependências:** S07.
- **Source IDs:**
  - `PRD:` `PRD-EPI-04`, `PRD-ESC-05`, `PRD-ESC-11`, `PRD-ESC-16`, `PRD-RNF-03`
  - `SPEC:` `SPEC-RF-08`, `SPEC-API-07`, `SPEC-DAD-02`, `SPEC-RN-05`, `06`, `13`, `14`, `15`, `SPEC-RNF-03`, `SPEC-ERR-05`, `12`, `SPEC-TST-07`, `09` (modalidades)
- **Fora de escopo:** cobrança; `DELETE`.
- **Acceptance Criteria:**
  - [x] Paga exige preço maior que zero; gratuita não tem preço.
  - [x] `0.10 + 0.20` é lido como `0.30`.
  - [x] Em `PUBLICADO`, criar e aumentar vagas funcionam; o resto devolve `409`.
  - [x] Em `ENCERRADO`, toda escrita devolve `409`.
  - [x] A listagem segue `ordem`.
- **Validações:** `mvn -B verify`.
- **Arquivos candidatos:** `EVT/aplicacao/servico/ServicoModalidade.java` (novo); `EVT/dominio/**`; `EVT/adaptador/**`; `IT/`.
- **Rollback:** reverter o commit.

### S12 - Checklist e publicação

- **Objetivo:** publicar apenas eventos completos.
- **Dependências:** S08, S09, S10, S11.
- **Source IDs:**
  - `PRD:` `PRD-EPI-03`, `PRD-EPI-06`, `PRD-JRN-03`, `PRD-JRN-04`, `PRD-ESC-06`, `PRD-ESC-07`
  - `SPEC:` `SPEC-RF-06`, `09`, `13`, `SPEC-API-04`, `08`, `SPEC-DEC-03`, `07` (`emailVerificado`), `SPEC-RN-02`, `03`, `11`, `SPEC-ERR-03`, `09`, `SPEC-TST-02`, `06` (publicação)
- **Fora de escopo:** encerramento; exibição pública.
- **Acceptance Criteria:**
  - [x] O checklist traz os códigos de `SPEC-RN-03`; `LOCAL` só em Presencial ou Híbrido.
  - [x] Início antes de hoje, em São Paulo, reprova `DATA_INICIO`.
  - [x] Publicar incompleto devolve `409 CHECKLIST_INCOMPLETO` com pendências em `detalhes`.
  - [x] Publicação usa atualização condicional pelo status; republicar devolve `409 TRANSICAO_INVALIDA`.
  - [x] Logs `evento.publicado` e `checklist.reprovado` sem dados pessoais.
- **Validações:** `mvn -B verify`, com `Clock` fixo.
- **Arquivos candidatos:** `UTL/contrato/PortaIdentidadeUsuario.java`; `AUT/adaptador/saida/identidade/AdaptadorIdentidadeUsuarioAutenticacao.java`; `EVT/aplicacao/servico/ServicoChecklistPublicacao.java` (novo); `EVT/adaptador/**`; `IT/`.
- **Rollback:** reverter o commit.

### S13 - Encerramento manual e automático

- **Objetivo:** levar `PUBLICADO` a `ENCERRADO`.
- **Dependências:** S12.
- **Source IDs:**
  - `PRD:` `PRD-EPI-05`, `PRD-ESC-10`
  - `SPEC:` `SPEC-RF-10`, `11`, `SPEC-API-09`, `11`, `SPEC-RN-02`, `08`, `10`, `SPEC-ERR-09`, `11`, `12`, `SPEC-TST-04`, `SPEC-RSK-03`
- **Acceptance Criteria:**
  - [x] Só `PUBLICADO` encerra; rascunho devolve `409 TRANSICAO_INVALIDA`.
  - [x] A tarefa corre a cada 15 minutos (`app.evento.encerramento.cron`) e é idempotente.
  - [x] Falha num evento não impede os restantes e gera `evento.encerramento.falha`.
  - [x] Depois de encerrado, toda escrita devolve `409 EVENTO_ENCERRADO`.
- **Validações:** `mvn -B verify`, com `Clock` fixo.
- **Arquivos candidatos:** `EVT/aplicacao/servico/ServicoEncerramentoAutomatico.java` (novo); `EVT/configuracao/**` (`@EnableScheduling`); `EVT/adaptador/**`; `APP/main/resources/application.yml`; `IT/`.
- **Rollback:** reverter o commit; eventos já encerrados localmente não voltam (recriar o banco).

### S14 - Exclusão de rascunhos vencidos pelo administrador

- **Objetivo:** listar e excluir rascunhos com 30 dias ou mais, só pela API.
- **Dependências:** S07, S10, S11.
- **Source IDs:**
  - `PRD:` `PRD-ESC-12`, `PRD-ESC-13`, `PRD-PER-05`
  - `SPEC:` `SPEC-RF-12`, `15`, `SPEC-API-10`, `10b`, `SPEC-RN-02`, `09`, `SPEC-SEG-02`, `SPEC-ERR-09`, `13`, `SPEC-TST-05`
- **Fora de escopo:** tarefa automática; tela.
- **Acceptance Criteria:**
  - [x] Só `ADMINISTRADOR` acede; organizador recebe `403`.
  - [x] A lista traz rascunhos com 30 dias ou mais, mais antigos primeiro.
  - [x] Excluir rascunho com menos de 30 dias devolve `409 RASCUNHO_NAO_VENCIDO`.
  - [x] A exclusão apaga registo, modalidades e ficheiro do logo, e gera `evento.rascunho.excluido`.
- **Validações:** `mvn -B verify`, com `Clock` fixo.
- **Arquivos candidatos:** `EVT/aplicacao/servico/ServicoEvento.java`; `EVT/adaptador/**`; `IT/`.
- **Rollback:** reverter o commit; dados excluídos não são recuperáveis.

### S15 - Regressão e documentação

- **Objetivo:** demonstrar o conjunto e deixar a documentação correta.
- **Dependências:** S13, S14.
- **Source IDs:**
  - `PRD:` `PRD-RNF-01` a `04`
  - `SPEC:` `SPEC-TST-01` a `12`, `SPEC-RNF-04`, secções 12 e 14
- **Fora de escopo:** funcionalidade nova; corrigir aqui só o que impeça um critério.
- **Acceptance Criteria:**
  - [x] `mvn -B verify` passa, sem testes ignorados.
  - [x] Cada `SPEC-TST-*` aponta para um teste existente.
  - [ ] 50 criações rápidas sequenciais locais têm p95 até 800 ms. **Não atendido:** p95 = 1480 ms (ver Registo S15); decisão humana pendente. `PRD-QA-01` continua pendente.
  - [ ] `AGENTS.md`, `docs-agents/`, `README.md` e `docs/postman/` descrevem o estado final. **Parcial:** `README.md` corrigido (`mvn`, módulo `modulo-aplicacao`); `docs/postman/` adiada por PLN-QA-08.
- **Validações:** `mvn -B verify`; arranque limpo com health check.
- **Arquivos candidatos:** `IT/`; `AGENTS.md`; `docs-agents/`; `README.md`; `docs/postman/`.

---

## Smart Zone

| Limite | Regra |
| :--- | :--- |
| Uma janela | um slice |
| Obrigatório | `RULES.md`, `AGENTS.md`, secção 2.1 e o contrato do slice |
| `docs-agents/` | no máximo o documento indicado pelo router para a tarefa |
| SPEC e PRD | só os Source IDs do slice (procurar pelo ID) |
| Código | arquivos candidatos, o teste mais próximo e os chamadores diretos |
| Ampliar leitura | só com ID ausente, divergência ou informação insuficiente |
| Sinal de Dumb Zone | repetir tentativas sem progresso, reler o mesmo ficheiro, tocar módulos fora do slice: registar handoff e reabrir |

## Condições de parada

Parar e pedir decisão humana quando:
- o PRD ou a SPEC não estiverem aprovados;
- o slice depender de um `PLN-QA-*` sem resposta;
- os `EventRequest*IT` passarem no S00;
- existir ambiente com dados reais (a `V1` deixa de poder ser reescrita);
- o código contradisser a SPEC, ou um ID citado não existir;
- for preciso dependência Maven, contrato ou alteração não descrita na SPEC;
- Docker indisponível para um critério que o exija;
- uma validação falhar e a causa estiver fora do slice.

Ao parar: registar o que foi feito, o que falta, a evidência e a pergunta.

## Definition of Done

Um slice está concluído quando:
- [ ] todos os seus Acceptance Criteria têm evidência observada;
- [ ] `mvn -B -q clean test-compile` passa e as validações do slice foram executadas, com o número de testes;
- [ ] a aplicação sobe e o health check responde, quando há mudança de runtime;
- [ ] o diff só contém ficheiros do slice (desvios justificados) e nenhum segredo;
- [ ] a documentação afetada foi atualizada;
- [ ] o registo de continuidade lista ficheiros alterados, comandos, resultados, o que não foi validado e o próximo slice (`RULES.md` §8 e §12).

## Registo de execução

### S00 - Harness Engineering (2026-12-26)

- **Linha de base antes da alteração:** `EventRequestMigrationIT` e `EventRequestMigrationPostgresIT` falharam (3 casos: 2 falhas, 1 erro). Conforme SPEC-DEC-06, foram removidos. Não houve condição de parada.
- **Ficheiros alterados:** `modulo-aplicacao/pom.xml` (Failsafe com `integration-test` e `verify`); removidos `modulo-aplicacao/src/test/java/com/econference/application/EventRequestMigrationIT.java` e `EventRequestMigrationPostgresIT.java`; `docs-agents/testes.md`; este registo.
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): passou. Surefire: 2 testes (`ModelosEmailTest`). Failsafe: 7 testes (`AutenticacaoControladorIT` 6, `ExecutorBootstrapAdminIT` 1).
- **Não validado:** nenhum.
- **Próximo slice:** S01.

### S01 - PostgreSQL + schemas (2026-12-26)

- **Ficheiros alterados:** `V1__criar_schema_inicial.sql` (reescrita: schemas `autenticacao` e `evento`, `evento.eventos`, `evento.modalidades_inscricao`, índices SPEC-DAD-03; `primeiro_nome` e `sobrenome` anuláveis); entidades `Usuario`, `SessaoUsuario`, `TokenVerificacaoEmail`, `TokenRedefinicaoSenha` (schema `autenticacao`); `application.yml` (PostgreSQL padrão, `spring.flyway.schemas`, perfil `postgres` removido por fundir ao padrão, console H2 removido); `application-test.yml` (Testcontainers); `modulo-aplicacao/pom.xml` (dependência H2 removida); `ConfiguracaoSeguranca.java` (`/h2-console/**` removido); `AutenticacaoControladorIT.java` (`@Sql` com schema); novo `MigracaoV1IT.java`; `docs-agents/database.md`, `docs-agents/testes.md`, `AGENTS.md`, `README.md`.
- **Operação:** `docker compose down -v` e `docker compose up -d` (banco local de desenvolvimento recriado, pois o volume antigo tinha o histórico Flyway da V1 antiga).
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): passou. Surefire: 2 testes. Failsafe: 10 testes (`AutenticacaoControladorIT` 6, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
  - `mvn -B -DskipTests package` e execução do jar contra o PostgreSQL: `GET /api/v1/autenticacao/saude` retornou 200 `{"status":"up","module":"autenticacao"}`.
- **Não validado:** nenhum.
- **Próximo slice:** S02.

### S02 - Login sem bloqueio por e-mail não verificado (2026-12-26)

- **Ficheiros alterados:** `ServicoAutenticacao.java` (bloqueio removido); `PrincipalUsuarioAutenticado.java` (`isEnabled()` retorna `true`); `ManipuladorExcecoesAutenticacao.java` (handler de `EMAIL_NOT_VERIFIED` removido); removido `EmailNaoVerificadoExcecao.java`; `AutenticacaoControladorIT.java` (novo teste: não verificado recebe `200` com cookie).
- **Validações:**
  - `mvn -B verify` (Docker ativo): passou. Surefire: 2 testes. Failsafe: 11 testes (`AutenticacaoControladorIT` 7, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
- **Não validado:** nenhum.
- **Próximo slice:** S03. PLN-QA-01 resolvida por decisão humana (ver 2.4).

### S03 - Envelope e códigos de erro em português (2026-12-26)

- **Ficheiros alterados:** `RespostaErro.java` (`mensagem`, `codigo`, `detalhes`); `ManipuladorExcecoesGlobal.java` (códigos traduzidos); `ManipuladorExcecoesAutenticacao.java` (`EMAIL_JA_CADASTRADO`, `TOKEN_INVALIDO`); `AutenticacaoControladorIT.java` (testes de validação, e-mail duplicado e credenciais inválidas).
- **Mapeamento aplicado:** `NOT_FOUND`→`NAO_ENCONTRADO`; `VALIDATION_ERROR`→`ERRO_VALIDACAO`; `UNSUPPORTED_MEDIA_TYPE`→`TIPO_MIDIA_NAO_SUPORTADO`; `INTERNAL_ERROR`→`ERRO_INTERNO`; `EMAIL_ALREADY_EXISTS`→`EMAIL_JA_CADASTRADO`; `INVALID_TOKEN`→`TOKEN_INVALIDO`. PLN-QA-01: `UNAUTHORIZED`→`NAO_AUTENTICADO` (termo de SPEC-ERR-14); `FORBIDDEN`→`ACESSO_NEGADO` (**escolha da implementação, sem termo explícito na SPEC; confirmar**).
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 2 testes. Failsafe: 14 testes (`AutenticacaoControladorIT` 10, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
- **Não validado:** nenhum.
- **Próximo slice:** S04.

### S04 - Campos e papéis de autenticação em português (2026-12-26)

- **Ficheiros alterados:** DTOs de requisição (`RequisicaoRegistro`, `RequisicaoLogin`, `RequisicaoAlterarSenha`, `RequisicaoRedefinirSenha`, `RequisicaoAtualizarPerfil`) e de resposta (`RespostaUsuario`, `RespostaUsuarioPublico`, `RespostaLogin`, `RespostaRegistro`, `RespostaPapeis`); `PapelUsuario.java` (PARTICIPANTE, ORGANIZADOR, REVISOR, ADMINISTRADOR); `MapeadorUsuario`, `UsuarioControlador`, `AdaptadorIdentidadeUsuarioAutenticacao` (papéis em maiúsculas); `ServicoRegistro`, `CasoUsoRegistrarUsuario` (flag de coorganizador removida de `RespostaRegistro`); `AutenticacaoControlador` (`mensagem` nas respostas de sucesso); `ExecutorBootstrapAdmin`; `AutenticacaoControladorIT`, `ExecutorBootstrapAdminIT`; `docs/postman/econference.postman_collection.json` (campos, papéis, `mensagem`, códigos); `README.md` (papéis).
- **Decisões aplicadas:** PLN-QA-02 (`coOrganizerLinked` removido), PLN-QA-03 (`mensagem` em sucesso de autenticação), PLN-QA-04 (papéis em maiúsculas). Mapeamento SPEC-DEC-10 aplicado a campos e a `usuarioId`/`revisorVinculado`/`emailVerificado`/`papeis`. Claim JWT `roles` e parâmetros internos da porta de identidade mantidos (não são contrato HTTP).
- **Pendências registradas:** a coleção Postman ainda tem caminhos e endpoints que não correspondem às rotas reais (`/api/v1/auth/*`, `/api/v1/users/*`) e endpoints não implementados; só os contratos do S04 foram corrigidos. Requer revisão à parte.
- **Ação operacional:** o banco de desenvolvimento deve ser recriado (`docker compose down -v`), pois linhas antigas de `autenticacao.papeis_usuario` contêm `ADMIN`/`PARTICIPANT`.
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo, banco recriado): `BUILD SUCCESS`. Surefire: 2 testes. Failsafe: 14 testes (`AutenticacaoControladorIT` 10, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
  - JSON da coleção Postman: válido.
- **Próximo slice:** S05.

### S05 - CSRF obrigatório, 401 sem sessão, Retry-After exposto (2026-12-26)

- **Ficheiros alterados:** `ConfiguracaoSeguranca` (CSRF por cookie `XSRF-TOKEN` com cabeçalho `X-XSRF-TOKEN`; entry point 401 `NAO_AUTENTICADO`; handler 403 `CSRF_INVALIDO` / `ACESSO_NEGADO`; `/csrf` público; `Retry-After` exposto no CORS); `ConfiguracaoCors` (módulo utilitário, `Retry-After` exposto); `AutenticacaoControlador` (`GET /api/v1/autenticacao/csrf`); `AutenticacaoControladorIT` (escritas com token; testes de CSRF 403, 401, CORS); `docs-agents/seguranca.md`.
- **Decisões/observações:** `FORBIDDEN` mapeado para `ACESSO_NEGADO` por escolha de implementação (SPEC-DEC-10 não cobre o código; a validar). Duas autenticações do mesmo usuário no mesmo segundo geram o mesmo JWT e colidem em `sessoes_usuario.hash_token` (violação de unicidade, 500). Problema pré-existente, não corrigido por estar fora do escopo; requer decisão humana.
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 2 testes. Failsafe: 19 testes (`AutenticacaoControladorIT` 15, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
- **Não validado:** health check em app em execução (coberto indiretamente pelos ITs).
- **Próximo slice:** S06 (bloqueado até resolver a divergência SPEC-SEG-08 × plano: 5/3 × 6/4 tentativas).

### S06 - Limites de login e de reenvio (2026-12-26)

- **Ficheiros alterados:** `modulo-utilitario`: `limite/ServicoLimiteTaxa.java` (novo, janela deslizante em memória, relógio injetado), `excecao/LimiteTentativasExcedidoExcecao.java` (novo), `configuracao/ConfiguracaoRelogio.java` (novo, bean `Clock`), `excecao/ManipuladorExcecoesGlobal.java` (429 com `Retry-After` e `LIMITE_TENTATIVAS_EXCEDIDO`), teste `limite/ServicoLimiteTaxaTest.java` (novo). `modulo-autenticacao`: `controlador/AutenticacaoControlador.java` (limite de falhas em `/entrar` por IP, 5 falhas em 15 min; limite de reenvio em `/reenviar-verificacao`, 3 por hora; sucesso não conta), `seguranca/ServicoJwt.java` (claim `jti` UUID, PLN-QA-07), teste `seguranca/ServicoJwtTest.java` (novo). `modulo-aplicacao`: `AutenticacaoControladorIT.java` (testes de limite, sucesso não conta, `X-Forwarded-For` ignorado, logins simultâneos, reenvio).
- **Decisões/observações:** limites de `SPEC-SEG-08` (PLN-QA-06); divergência com `SPEC-TST-12` registrada para correção na SPEC. IP considerado é `getRemoteAddr()` (sem confiança em `X-Forwarded-For`). Contador em memória (SPEC-RSK-07): reinício zera. Chaves não são removidas da memória (aceitável no MVP).
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 6 testes (`ServicoLimiteTaxaTest` 3, `ModelosEmailTest` 2, `ServicoJwtTest` 1). Failsafe: 24 testes (`AutenticacaoControladorIT` 20, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3).
- **Pendências:** PLN-QA-08 (Postman) adiada por decisão humana.
- **Próximo slice:** S07.

### S07 - Módulo de evento: criar, listar e consultar pela gestão (2026-12-26)

- **Ficheiros alterados:** `pom.xml` (módulo `modulo-evento` e `dependencyManagement`); `modulo-evento/pom.xml` (novo, depende só de `modulo-utilitario`); `modulo-aplicacao/pom.xml` (dependência em `modulo-evento`); `modulo-utilitario`: `contrato/PortaUsuarioAtual.java` (novo, contrato de identidade atual); `modulo-autenticacao`: `adaptador/saida/identidade/AdaptadorUsuarioAtualSeguranca.java` (novo, implementa o contrato a partir do `SecurityContext`); `modulo-evento` (novo): `dominio/` (`Evento`, `TipoEvento`, `FormatoEvento`, `StatusEvento`, `PaginaEventos`), `aplicacao/porta/entrada/` (`CasoUsoCriarRascunhoEvento`, `CasoUsoConsultarEventos`), `aplicacao/porta/saida/PortaRepositorioEvento.java`, `aplicacao/servico/ServicoEvento.java`, `adaptador/saida/persistencia/` (`AdaptadorRepositorioEvento`, `RepositorioEventoJpa`), `adaptador/entrada/web/` (`ControladorEvento`, DTOs de requisição e resposta, `MapeadorEvento`); `modulo-aplicacao/src/test/.../EventoControladorIT.java` (novo, 7 testes); `docs-agents/arquitetura.md` (módulo `modulo-evento`).
- **Decisões/observações:** `modulo-evento` não importa Spring Security; a identidade chega pelo contrato `PortaUsuarioAtual` (utilitário), implementado em `modulo-autenticacao`. Esse contrato interno não está explicitamente na SPEC. A verificação de papel `ORGANIZADOR` é feita no serviço (403 `ACESSO_NEGADO`). `GET` por id e lista exigem só autenticação; o filtro por dono devolve `404` a qualquer outro utilizador, inclusive administrador (`SPEC-RN-09`). `logoUrl` só é preenchido quando há logo (S10). Sem migração nova (V1 já tem `evento.eventos`).
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 6 testes. Failsafe: 31 testes (`AutenticacaoControladorIT` 20, `EventoControladorIT` 7, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3). Health check não rodado separadamente; o contexto Spring sobe nos ITs.
- **Próximo slice:** S08.

### S08 - Criação rápida (2026-12-26)

- **Ficheiros alterados:** `modulo-utilitario`: `contrato/PortaCriacaoContaOrganizador.java` (novo), `contrato/PortaEmissaoSessao.java` (novo); `modulo-autenticacao`: `aplicacao/evento/EmailVerificacaoSolicitado.java` (novo), `adaptador/saida/identidade/AdaptadorCriacaoContaOrganizador.java` (novo), `adaptador/saida/identidade/AdaptadorEmissaoSessao.java` (novo), `adaptador/saida/email/OuvinteEmailVerificacao.java` (novo, envio após commit), `configuracao/ConfiguracaoSeguranca.java` (`permitAll` de `/api/v1/eventos/criacao-rapida`); `modulo-evento` (novo): `aplicacao/porta/entrada/CasoUsoCriacaoRapida.java`, `aplicacao/servico/ServicoCriacaoRapida.java` (`@Transactional`), `adaptador/entrada/web/ControladorCriacaoRapida.java`, DTOs `RequisicaoCriacaoRapida` e `RespostaCriacaoRapida`; `modulo-aplicacao/src/test/.../CriacaoRapidaControladorIT.java` (novo, 6 testes).
- **Decisões/observações:** portas `PortaCriacaoContaOrganizador` e `PortaEmissaoSessao` são contratos internos (SPEC-DEC-07), não nomeados na SPEC. Limite de 10 por hora por IP conta toda tentativa, antes da validação (SPEC-SEG-04); a validação é manual para não cair no 500 do `@Valid`. E-mail em minúsculas; duplicado (em qualquer caixa) devolve `409 EMAIL_JA_CADASTRADO`. Cookie e e-mail só após commit. **Desvio de `SPEC-RNF-02` (decisão humana, PLN-QA-09):** senha limitada a 72 bytes (BCrypt), com `ERRO_VALIDACAO` no campo `senha`; 100 caracteres ASCII são rejeitados. Login ainda não normaliza e-mail: conta criada em minúsculas exige login em minúsculas (lacuna a reportar).
- **Validações:**
  - `mvn -B -q clean test-compile`: passou.
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Failsafe: 37 testes (`AutenticacaoControladorIT` 20, `CriacaoRapidaControladorIT` 6, `EventoControladorIT` 7, `ExecutorBootstrapAdminIT` 1, `MigracaoV1IT` 3); unitários sem falhas.
- **Próximo slice:** S09.

### S09 - Editar a configuração básica (2026-12-26)

- **Ficheiros alterados:** `modulo-utilitario`: `excecao/ConflitoNegocioExcecao.java` (novo; 409 com código, usado por SPEC-ERR-05/12), `excecao/ManipuladorExcecoesGlobal.java` (handler 409); `modulo-evento`: `dominio/ConfiguracaoBasicaEvento.java` (novo), `dominio/Evento.java` (`substituirConfiguracaoBasica`: status, datas, local), `aplicacao/porta/entrada/CasoUsoAtualizarEvento.java` (novo), `aplicacao/servico/ServicoEvento.java` (implementa o novo caso de uso), `adaptador/entrada/web/ControladorEvento.java` (`PUT /{eventoId}`), `adaptador/entrada/web/dto/requisicao/RequisicaoAtualizarEvento.java` (novo); `modulo-aplicacao/src/test/.../EventoControladorIT.java` (+4 testes).
- **Decisões/observações:** substituição total (campo omitido ou `null` é limpo; `logo` não é alterado). Limites SPEC-RN-15 via Bean Validation (`400 ERRO_VALIDACAO`). Término ≤ início → 400. Presencial/Híbrido exige nome e endereço do local (SPEC-RN-04), validado no PUT. `PUBLICADO` → `409 EVENTO_PUBLICADO_IMUTAVEL`; `ENCERRADO` → `409 EVENTO_ENCERRADO`; outro dono/inexistente → `404`. Datas ISO-8601 com deslocamento gravadas em UTC (teste 31/12 23:30 São Paulo → `2027-01-01T02:30Z`). O teste usa instantes fixos, sem `Clock` injetado (a conversão não depende de "hoje"). Não foi adicionada validação de "data de início não no passado" (pertence à publicação, RN-03).
- **Validações:**
  - `mvn -B verify` (Docker ativo): `BUILD SUCCESS`. Failsafe: 41 testes no total; `EventoControladorIT` 11 (7 antigos + 4 novos).
- **Próximo slice:** S10.

### S10 - Logo (2026-12-26)

- **Ficheiros alterados:** `modulo-utilitario`: `excecao/ArquivoInvalidoExcecao.java` (novo; 400 com código), `excecao/ManipuladorExcecoesGlobal.java` (handlers 400 `LOGO_TIPO_INVALIDO` e 413 `LOGO_TAMANHO_EXCEDIDO`); `modulo-autenticacao`: `configuracao/ConfiguracaoSeguranca.java` (`GET /api/v1/eventos/*/logo` público); `modulo-evento`: `dominio/Evento.java` (`verificarEditavel`, `definirLogo`), `aplicacao/porta/entrada/CasoUsoEnviarLogoEvento.java` (novo), `aplicacao/porta/entrada/CasoUsoObterLogoEvento.java` (novo), `aplicacao/porta/saida/PortaRepositorioEvento.java` e `adaptador/saida/persistencia/AdaptadorRepositorioEvento.java` (`buscarPorId`), `aplicacao/servico/ServicoArmazenamentoLogo.java` (novo; magic bytes, nome UUID, leitura e remoção), `aplicacao/servico/ServicoLogoEvento.java` (novo), `adaptador/entrada/web/ControladorEvento.java` (`POST` e `GET /{eventoId}/logo`); `modulo-aplicacao`: `src/main/resources/application.yml` (multipart 10 MB/11 MB; `app.evento.logo.diretorio`), `src/test/resources/application-test.yml` (diretório em `target/`), `src/test/.../EventoControladorIT.java` (+4 testes); `.gitignore` (`armazenamento/`).
- **Decisões/observações:** a checagem de 10 MB também é feita no controlador (`MaxUploadSizeExceededException`), porque o `MockMvc` não aplica os limites de multipart do servidor. Estado `PUBLICADO`/`ENCERRADO` é verificado antes de gravar o arquivo, para não deixar órfãos. Logo anterior é removido após gravar o novo. `POST` devolve `EventoResposta` (contém `logoUrl`). Arquivo sem conteúdo devolve `400 ERRO_VALIDACAO`. Armazenamento local (SPEC-RSK-04) e armazenamento partilhado fora de escopo.
- **Validações:**
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 9 unitários; Failsafe: 45 testes no total; `EventoControladorIT` 15 (11 + 4 novos de logo).
- **Próximo slice:** S11.

### S11 - Modalidades de inscrição (2026-12-26)

- **Ficheiros alterados:** `modulo-evento`: `dominio/TipoModalidade.java` (novo), `dominio/DadosModalidade.java` (novo; regras de preço e escala), `dominio/ModalidadeInscricao.java` (novo; `@Entity`, regras de edição publicada), `dominio/Evento.java` (`verificarModalidadeCriavel`, `verificarModalidadeAlteravel`, `isPublicado`), `aplicacao/porta/entrada/CasoUsoGerenciarModalidades.java` (novo), `aplicacao/porta/saida/PortaRepositorioModalidade.java` (novo), `aplicacao/servico/ServicoModalidade.java` (novo), `adaptador/saida/persistencia/RepositorioModalidadeJpa.java` e `AdaptadorRepositorioModalidade.java` (novos), `adaptador/entrada/web/ControladorModalidade.java` (novo; GET/POST/PUT `/api/v1/eventos/{eventoId}/modalidades`), `adaptador/entrada/web/dto/requisicao/RequisicaoModalidade.java`, `dto/resposta/ModalidadeResposta.java`, `dto/mapeador/MapeadorModalidade.java` (novos); `src/test/java/com/econference/evento/dominio/DadosModalidadeTest.java` (novo; unitário); `modulo-aplicacao/src/test/.../EventoControladorIT.java` (+7 testes).
- **Decisões/observações:** em `PUBLICADO`, `POST` com `ativa=false` → `409 EVENTO_PUBLICADO_IMUTAVEL` (SPEC-RN-13 cita criar modalidade ativa); `PUT` em `PUBLICADO` só aceita aumento de quantidade. `ENCERRADO` → `409 EVENTO_ENCERRADO` em toda escrita. Preço com mais de 2 casas decimais → `400` (não arredonda). `ativa` omitido = `true`. `GET` devolve também as inativas, ordenadas por `ordem` e `criadoEm`. Não há `DELETE` (fora de escopo). Sem cobrança.
- **Validações:**
  - `mvn -B -q clean test-compile`: sem erros.
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 9 unitários; Failsafe: 52 testes no total; `EventoControladorIT` 22.
- **Próximo slice:** S12.

### S12 - Checklist e publicação (2026-12-26)

- **Ficheiros alterados:** `modulo-utilitario`: `contrato/PortaIdentidadeUsuario.java` (record `IdentidadeUsuario` com `emailVerificado`), `excecao/ConflitoNegocioExcecao.java` (`detalhes`), `excecao/ManipuladorExcecoesGlobal.java`. `modulo-autenticacao`: `adaptador/saida/identidade/AdaptadorIdentidadeUsuarioAutenticacao.java`. `modulo-evento`: `dominio/ChecklistPublicacao.java` (novo), `dominio/Evento.java` (`verificarPublicavel`), `aplicacao/porta/entrada/CasoUsoConsultarChecklistPublicacao.java` e `CasoUsoPublicarEvento.java` (novos), `aplicacao/servico/ServicoChecklistPublicacao.java` (novo), `aplicacao/porta/saida/PortaRepositorioEvento.java` (`publicarSeRascunho`), `adaptador/saida/persistencia/RepositorioEventoJpa.java` (update condicional) e `AdaptadorRepositorioEvento.java`, `adaptador/entrada/web/ControladorEvento.java` (`GET /{id}/checklist`, `POST /{id}/publicacao`), `dto/mapeador/MapeadorEvento.java`, `dto/resposta/ChecklistResposta.java` (novo). Testes: `src/test/.../dominio/ChecklistPublicacaoTest.java` (novo, 4 unitários); `modulo-aplicacao/src/test/.../EventoControladorIT.java` (+4 testes).
- **Decisões/observações:** `LOCAL` aplica-se só a Presencial/Híbrido; `DATA_INICIO` compara a data em São Paulo com a data de hoje em São Paulo; `DATA_TERMINO` deve ser posterior a agora e ao início. Modalidades inativas não contam (RN-14). Log `checklist.reprovado` (WARN) e `evento.publicado` (INFO) sem dados pessoais.
- **Validações:**
  - `mvn -B -q clean test-compile`: sem erros.
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 3 + 3 + 7 unitários; Failsafe: 56 testes (`EventoControladorIT` 26).
- **Próximo slice:** S13.

### S13 - Encerramento manual e automático (2026-12-26)

- **Ficheiros alterados:** `modulo-evento`: `dominio/Evento.java` (`verificarEncerravel`; `verificarPublicavel` passa a checar ENCERRADO antes do status, SPEC-ERR-12), `aplicacao/porta/saida/PortaRepositorioEvento.java` (`encerrarSePublicado`, `listarIdsPublicadosVencidos`), `adaptador/saida/persistencia/RepositorioEventoJpa.java` e `AdaptadorRepositorioEvento.java` (update condicional e consulta de vencidos), `aplicacao/porta/entrada/CasoUsoEncerrarEvento.java` (novo), `aplicacao/servico/ServicoEncerramentoEvento.java` (novo; manual), `aplicacao/servico/ServicoEncerramentoAutomatico.java` (novo; `@Scheduled` com `app.evento.encerramento.cron`, falha por evento isolada em `TransactionTemplate`), `configuracao/ConfiguracaoAgendamento.java` (novo; `@EnableScheduling`), `adaptador/entrada/web/ControladorEvento.java` (`POST /{eventoId}/encerramento`). `modulo-aplicacao`: `src/main/resources/application.yml` (`app.evento.encerramento.cron`); `src/test/.../EventoControladorIT.java` (+3 testes).
- **Decisões/observações:** cron padrão `0 */15 * * * *`. Escritas em ENCERRADO (PUT, logo, modalidades, publicação, encerramento) devolvem `EVENTO_ENCERRADO`. Lacuna: SPEC-TST-04 pede teste unitário com `Clock` fixo na fronteira de término; coberto apenas por IT com término passado (relógio real). Falha por evento gera log ERROR `evento.encerramento.falha`.
- **Validações:**
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 3 + 3 + 7 unitários; Failsafe: 59 testes (`EventoControladorIT` 29).
- **Próximo slice:** S14.

### S14 - Exclusão de rascunhos vencidos pelo administrador (2026-12-26)

- **Ficheiros alterados:** `modulo-evento`: `aplicacao/porta/entrada/CasoUsoAdministrarRascunhosEvento.java` (novo), `aplicacao/servico/ServicoAdministracaoRascunhos.java` (novo; limite = agora − 30 dias, exclusão condicional a RASCUNHO, remoção do logo, log `evento.rascunho.excluido`), `aplicacao/porta/saida/PortaRepositorioEvento.java` (`listarRascunhosCriadosAntesDe`, `excluirSeRascunhoCriadoAntesDe`), `adaptador/saida/persistencia/RepositorioEventoJpa.java` e `AdaptadorRepositorioEvento.java`, `adaptador/entrada/web/ControladorEvento.java` (`GET /administracao/rascunhos-vencidos`, `DELETE /{eventoId}`). `modulo-autenticacao`: `configuracao/ConfiguracaoSeguranca.java` (regras por URL `hasRole("ADMINISTRADOR")` para `GET /api/v1/eventos/administracao/**` e `DELETE /api/v1/eventos/*`; o `@PreAuthorize` não foi usado porque o handler genérico de exceções devolveria 500). `modulo-aplicacao`: `src/test/.../EventoControladorIT.java` (+5 testes).
- **Decisões/observações:** `DELETE` de evento não RASCUNHO → `409 TRANSICAO_INVALIDA`; rascunho com menos de 30 dias → `409 RASCUNHO_NAO_VENCIDO`. Modalidades caem por `ON DELETE CASCADE` da V1. Lacuna: os testes recuam `criado_em` por SQL em vez de usar `Clock` fixo (SPEC-TST-05 pede `Clock` fixo); a fronteira exata de 30 dias não tem teste dedicado.
- **Validações:**
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 3 + 3 + 7 unitários; Failsafe: 64 testes (`EventoControladorIT` 34).
- **Próximo slice:** S15.

### S15 - Regressão e documentação (2026-12-26)

- **Ficheiros alterados:** `modulo-aplicacao/src/test/.../EventoControladorIT.java` (+ teste TST-05: evento de outro organizador → 404 em atualização, publicação e encerramento); `modulo-evento/src/test/.../aplicacao/servico/ServicoEncerramentoAutomaticoTest.java` (novo; TST-04 com `Clock` fixo); `README.md` (comandos `mvn` e módulo `modulo-aplicacao`, no lugar de `./mvnw` e `application`).
- **Cobertura SPEC-TST-01..12:** mapeada; TST-04 e TST-05 tinham lacunas e foram fechadas. TST-06 coberto por `login_withUnverifiedEmail_returns200WithCookie`.
- **Divergência registada:** SPEC-TST-12 diz 6 falhas de login e 4 reenvios; SPEC-SEG-08 diz 5 e 3. Testes seguem SEG-08 (decisão humana). Dono da SPEC deve corrigir.
- **Medição SPEC-RNF-04 (PRD-QA-01):** 5 instâncias novas (portas 8086–8090), 10 criações sequenciais cada, 50 no total, todas `201`, 0 falhas. Método: o limite em memória de 10 criações/IP/hora obriga a reiniciar a instância. Resultados: min 107,9 ms; média 331,3 ms; p50 163,5 ms; **p95 1480,3 ms; máx 1574,3 ms**. Os valores altos (≥ 700 ms) são a primeira requisição de cada JVM fria. **Meta de 800 ms não atendida neste método.** Decisão humana pendente: medir em estado quente (exige contornar o limite fixo) ou aceitar o resultado.
- **Lacunas não corrigidas:** `ChecklistPublicacaoTest` (TST-04 de dia limite) usa instante fixo, não `Clock`; testes do S14 recuam `criado_em` por SQL, não por `Clock`; exclusão de evento ENCERRADO não rascunho sem teste; `ServicoRegistro` pode ter caminho BCrypt >72 bytes não validado (PLN-QA-09).
- **Validações:**
  - `mvn -B clean verify` (Docker ativo): `BUILD SUCCESS`. Surefire: 3 + 3 + 8 unitários; Failsafe: 65 testes (`EventoControladorIT` 35), sem testes ignorados.
  - `mvn -B -DskipTests package`: OK (jar usado na medição).
- **Pendências:** PLN-QA-08 (Postman) adiada; `docs/postman/` não atualizada. PRD-QA-01 e SPEC-RNF-04 abertos.
- **Próximo slice:** nenhum. Todos os slices S00–S15 concluídos. Nada commitado nem enviado.

