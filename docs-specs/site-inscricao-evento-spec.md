# SPEC — Back-end de organizador convidado, período de inscrição, site do evento e inscrição

> **APROVADA COM CONDIÇÕES** — v0.2, em 2026-12-28, por usuário (masco54), junto com o PRD de referência (PRD-EVT-002 v0.2). Condições, **antes do lançamento**: métricas e evidências preenchidas (PRD-QA-01). Ver seção 18.
>
> Os IDs `SPEC-*` se repetem em outras SPECs. Fora deste documento, cite com o prefixo, por exemplo `SPEC-EVT-BE-002/SPEC-RF-01`. A SPEC de front-end consome a seção 8 como está escrita.

---

## 1. Identificação e controle

| Campo | Valor |
| :--- | :--- |
| Nome da funcionalidade ou iniciativa | Organizador convidado, período de inscrição, site do evento e inscrição — back-end |
| Identificador da SPEC | SPEC-EVT-BE-002 |
| PRD de referência | [prd-site-inscricao-evento.md](../../specs-econference/specs-site-inscricao-evento/prd-site-inscricao-evento.md), PRD-EVT-002 v0.2 (**aprovado com condições**). Regras detalhadas e autoritativas: [refinamento](../../specs-econference/specs-site-inscricao-evento/refinamento-organizador-convidado-inscricao-site.md) (`REF-`, `D1`–`D30`) |
| Definição técnica de referência | Não há documento separado: o design técnico está nesta SPEC ([fluxo AI-PDLC](<../../specs-econference/00 - ai-pdlc-fluxo-operacional.md>)). Base estendida: [SPEC-EVT-BE-001](../../specs-econference/specs-criacao-evento/spec-tecnica-backend-criacao-evento.md) |
| Épicos do PRD atendidos | PRD-EPI-01 a PRD-EPI-07 |
| Versão e status | v0.2 — aprovada com condições |
| Autor técnico | Copilot (assistente) |
| Aprovadores técnicos | Usuário (masco54), 2026-12-28 |
| Data da última revisão | 2026-12-28 |

---

## 2. Contexto e escopo técnico

- **Resumo técnico:** o `modulo-evento` ganha vínculo por evento para o organizador convidado, período de inscrição, endereço e tema do site, notícias, páginas e imagens, API pública do site, inscrição com controle de vagas, link de acompanhamento, lista de inscritos e CSV. O `modulo-autenticacao` ganha adaptadores para criar a conta do convidado, expor o e-mail do usuário e enviar os novos e-mails. O banco recebe a migração `V2`. A criação rápida de evento (módulo 3) passa a exigir nome e sobrenome do organizador.
- **Dentro do escopo técnico:** PRD-ESC-01 a 15 e 17 a 19. PRD-ESC-16 somente no registro do aceite (a página `/privacidade` é do front).
- **Fora do escopo técnico:** PRD-ESC-50 a 59.
- **Estado atual verificado no código:**
  - `modulo-evento` depende só de `modulo-utilitario`; portas entre módulos ficam em `modulo-utilitario/contrato`.
  - A posse do evento é o único controle: `PortaRepositorioEvento.buscarDoOrganizador` é usado por `ServicoEvento`, `ServicoModalidade`, `ServicoLogoEvento`, `ServicoChecklistPublicacao` e `ServicoEncerramentoEvento`.
  - `PapelUsuario` não tem co-organizador. `AdaptadorTokenConviteStub` sempre devolve `false`, e `ServicoRegistro` ignora o resultado para `tokenCoorganizador`.
  - `ModalidadeInscricao.atualizar` em evento publicado só aceita aumento de `quantidade` (não permite desativar nem reativar).
  - `ChecklistPublicacao` tem `LOGO`, `NOME`, `TITULO`, `TEMA`, `DATA_INICIO`, `DATA_TERMINO`, `LOCAL`, `FORMATO`, `MODALIDADE_ATIVA`, `EMAIL_VERIFICADO`. Não há `NOME_ORGANIZADOR`, e assim permanece (SPEC-QA-16).
  - `POST /eventos/criacao-rapida` não coleta nome nem sobrenome: `RequisicaoCriacaoRapida`, `ComandoCriacaoRapida` e `PortaCriacaoContaOrganizador.criarContaOrganizador(email, senha)` não os têm, e a conta é gravada com `primeiro_nome` e `sobrenome` nulos (colunas anuláveis). A resposta já devolve `usuario.primeiroNome` e `usuario.sobrenome`.
  - `ServicoEncerramentoAutomatico` encerra eventos vencidos a cada 15 minutos, por `encerrarSePublicado`.
  - CSRF: `CookieCsrfTokenRepository` em `ConfiguracaoSeguranca` exige `X-XSRF-TOKEN` em **todo** `POST`, `PUT`, `PATCH` e `DELETE`, inclusive anônimos como `criacao-rapida` (`CriacaoRapidaControladorIT`). Só o console H2 é ignorado.
  - Migração: existe só `V1__criar_schema_inicial.sql` (baseline reescrevível sem produção, `docs-agents/database.md`). PostgreSQL é o padrão; o perfil `local` roda as **mesmas** migrações em H2.
  - Não há biblioteca de sanitização de HTML nem geração de CSV.
- **Premissas técnicas:** Java 24, Spring Boot 3.4.4, uma instância da aplicação (limite de taxa em memória, arquivos em disco local), SMTP já configurado (PRD-DEP-02), módulo 3 implementado (PRD-DEP-01).

---

## 3. Requisitos funcionais

| ID | Requisito | Origem (PRD) | Prioridade |
| :--- | :--- | :--- | :--- |
| SPEC-RF-01 | O principal convida por e-mail; o sistema envia link com token válido por 7 dias | PRD-EPI-01, PRD-JRN-01, REF-RF-01, 02 | Must |
| SPEC-RF-02 | Convidado sem conta ativa a conta pelo link (nome, sobrenome, senha), com e-mail já verificado, e recebe sessão | PRD-JRN-01, REF-RF-03 | Must |
| SPEC-RF-03 | Convidado com conta (inclusive participante) entra e aceita o convite | PRD-JRN-01, REF-RF-03, REF-RN-34 | Must |
| SPEC-RF-04 | O convidado aceito acessa o evento e o vê em `GET /eventos`, identificado como `CONVIDADO` | PRD-JRN-01, REF-RF-04, D1 | Must |
| SPEC-RF-05 | O principal lista a equipe, reenvia e revoga convites e acessos | PRD-JRN-02, REF-RF-05 a 07 | Must |
| SPEC-RF-06 | Convite, reenvio, aceite e revogação são gravados em auditoria | PRD-ESC-02, REF-RF-08 | Must |
| SPEC-RF-07 | Organizadores configuram início, término e prorrogação do período de inscrição | PRD-EPI-02, PRD-JRN-03 | Must |
| SPEC-RF-08 | Após publicar, criar, aumentar vagas, desativar e reativar modalidade | PRD-EPI-02, D10 | Must |
| SPEC-RF-09 | Gravar o endereço do site, informar disponibilidade e sugerir pelo nome | PRD-EPI-03, PRD-JRN-04 | Must |
| SPEC-RF-10 | Checklist e publicação exigem endereço e período; a publicação reserva o endereço | PRD-ESC-15, REF-RN-36, 13 | Must |
| SPEC-RF-11 | API pública do site (início, menu, situação das inscrições) para evento publicado ou encerrado | PRD-EPI-03, PRD-ESC-07 | Must |
| SPEC-RF-12 | Criar, editar, publicar, despublicar, excluir e listar notícias | PRD-EPI-04, REF-RF-09 | Must |
| SPEC-RF-13 | Criar, editar, ordenar, publicar, despublicar, excluir e listar páginas | PRD-EPI-04, REF-RF-10 | Must |
| SPEC-RF-14 | Enviar e servir imagens de conteúdo e de capa | PRD-ESC-08, REF-RF-11 | Must |
| SPEC-RF-15 | Pré-visualizar o site antes da publicação | PRD-ESC-09, REF-RF-12 | Must |
| SPEC-RF-16 | Listar publicamente as modalidades ativas, com disponibilidade | PRD-EPI-05, REF-RF-14 | Must |
| SPEC-RF-17 | Inscrever sem login, confirmando na hora e sem cobrar | PRD-EPI-05, PRD-JRN-05, REF-RF-13 | Must |
| SPEC-RF-18 | E-mail já inscrito: não criar, avisar e reenviar o link | PRD-ESC-12, REF-RN-29 | Must |
| SPEC-RF-19 | Enviar, após o commit, o e-mail com o link de acompanhamento e registrar sucesso ou falha | PRD-EPI-06, REF-RF-15 | Must |
| SPEC-RF-20 | Consultar uma inscrição pelo token do link | PRD-EPI-06, PRD-JRN-06 | Must |
| SPEC-RF-21 | Organizadores listam inscritos, paginados | PRD-EPI-07, PRD-JRN-07 | Should |
| SPEC-RF-22 | Organizadores baixam os inscritos em CSV | PRD-EPI-07, REF-RF-16 | Should |
| SPEC-RF-23 | A exclusão administrativa de rascunho remove também os dados e arquivos novos | Consequência de PRD-ESC-04/08 sobre SPEC-EVT-BE-001/SPEC-RF-12 | Must |
| SPEC-RF-24 | A criação rápida de evento exige nome e sobrenome do organizador e os grava na conta | PRD-ESC-17, D20 | Must |
| SPEC-RF-25 | Evento publicado antes desta entrega preenche endereço do site e período de inscrição uma única vez | PRD-ESC-18, D23, REF-RN-55 | Must |
| SPEC-RF-26 | Organizador configura o design do site público (cores primária, secundária, texto e fundo; banner com foco; seções hero, sobre, botão de inscrição, notícias e páginas ligáveis) | PRD-ESC-18 | Must |
| SPEC-RF-27 | O design do site do evento tem um campo `template`, fixo em `MODERNO` por enquanto; o campo existe para suportar outros templates no futuro sem nova migração | Pedido do organizador (remodelar construtor, front) | Must |

---

## 4. Regras de negócio

| ID | Regra | Entidades ou telas afetadas | Origem |
| :--- | :--- | :--- | :--- |
| SPEC-RN-01 | Principal é `eventos.organizador_id`. Convidado é quem tem convite `ACEITO` no evento. Convidado configura evento (incluindo logo), modalidades, período, site, notícias e páginas, vê checklist, inscritos e CSV; não publica, não encerra, não convida, não revoga e não vê a equipe | SPEC-DAD-06 | D1, REF §7 |
| SPEC-RN-02 | O vínculo vale só para aquele evento e não concede `ORGANIZADOR` | SPEC-API-06 | REF-RN-05, 34 |
| SPEC-RN-03 | Revogação vale a partir da próxima requisição e não altera a conta | SPEC-API-04 | REF-RN-01, 02 |
| SPEC-RN-04 | Situações do convite: `PENDENTE`, `ACEITO`, `REVOGADO`, `EXPIRADO`. Expira em 7 dias ou quando o evento encerra, o que ocorrer primeiro; o reenvio gera novo token e novo prazo. "Enviado em" é a data do último envio ou reenvio | SPEC-DAD-06 | REF-RN-33, 47, D14, D21 |
| SPEC-RN-05 | Não convidar o próprio e-mail nem manter dois convites ativos (`PENDENTE` não expirado ou `ACEITO`) por e-mail e evento | SPEC-API-02 | REF-RN-04 |
| SPEC-RN-06 | Não se convida nem se reenvia em evento `ENCERRADO`; convites pendentes expiram no encerramento, manual ou automático, e não podem ser aceitos; revogar continua possível | SPEC-API-02 a 07 | REF-RN-06, D21 |
| SPEC-RN-07 | Só a conta do e-mail convidado aceita (comparação sem diferenciar maiúsculas). Link revogado, expirado ou desconhecido informa que o convite não é mais válido | SPEC-API-05 a 07 | REF-RN-03, 34 |
| SPEC-RN-08 | Revogado pode ser convidado de novo, e convite expirado pode ser reenviado enquanto o evento não encerrar | SPEC-API-02, 03 | REF-RF-07, D22 |
| SPEC-RN-09 | O que o convidado criou permanece após a revogação | SPEC-DAD-08 a 10 | REF-RN-35, D22 |
| SPEC-RN-10 | Término posterior ao início; prorrogação posterior ao término; havendo prorrogação, ela é o encerramento efetivo | SPEC-API-09, 10 | REF-RN-07 a 09 |
| SPEC-RN-11 | Término e prorrogação não passam do início do evento (`<=`). Se as datas do evento mudarem no rascunho, o `PUT` do evento é aceito e o checklist volta a reprovar | SPEC-API-09, 10, SPEC-DAD-01 | REF-RN-10, D8 |
| SPEC-RN-12 | Após publicar, início e término travam; a prorrogação só é incluída ou adiada, nunca antecipada nem removida. Evento `ENCERRADO` não altera o período. Única exceção à trava: SPEC-RN-31 | SPEC-API-09, 10 | REF-RN-12, D9 |
| SPEC-RN-13 | Publicar exige início e término, encerramento efetivo no futuro e SPEC-RN-10 e 11 atendidas | SPEC-API-35 | REF-RN-13 |
| SPEC-RN-14 | Inscrições abertas quando `inicio <= agora <= encerramentoEfetivo`, com evento `PUBLICADO`, modalidade ativa e vaga. `ENCERRADO` não aceita inscrições. Sem período configurado não há inscrição, e a API informa `NAO_CONFIGURADAS` (o site não mostra situação nem botão) | SPEC-API-30, 31 | REF-RN-14, 26, 50 |
| SPEC-RN-15 | Endereço: 3 a 60 caracteres, `a-z`, `0-9` e hífen, sem hífen nas pontas ou repetido; obrigatório para publicar | SPEC-API-11 a 13 | REF-RN-16, 36 |
| SPEC-RN-16 | Reservados: `login`, `register`, `verify-email`, `forgot-password`, `reset-password`, `events`, `organizer`, `admin`, `participant`, `reviewer`, `activate`, `event-request`, `organizer-activation`, `about`, `contact`, `news`, `api`, `convite`, `inscricao`, `privacidade`, `assets` | SPEC-API-11 a 13 | REF-RN-17 |
| SPEC-RN-17 | Endereço único, sem diferenciar maiúsculas, só entre `PUBLICADO` e `ENCERRADO`. Rascunho não reserva: fica com quem publicar primeiro, e os demais são avisados só na tela e no checklist, sem e-mail. Muda até a publicação; depois trava (exceção: SPEC-RN-31) | SPEC-DAD-04, 05 | REF-RN-15, 18, 36, 45, D16 |
| SPEC-RN-18 | Após publicar, modalidade: criar (ativa), aumentar vagas, desativar e reativar. Nome, tipo, preço e ordem travados. Desativar mantém inscrições feitas | SPEC-DAD-03 | REF-RN-39, 40 |
| SPEC-RN-19 | Notícia e página: `RASCUNHO` ou `PUBLICADA`; rascunho não aparece no site nem na prévia. Republicar mantém a data da primeira publicação. Criar e alterar é permitido em qualquer status do evento, inclusive `ENCERRADO`. Conteúdo com no máximo 100.000 caracteres, medidos no conteúdo sanitizado que é gravado | SPEC-API-14 a 28, 44 a 48 | REF-RN-19, 22, 42, 43, D17, D27 |
| SPEC-RN-20 | Endereço de página único no evento; `noticias` e `inscricao` reservados; 1 a 60 caracteres no mesmo formato do endereço do evento (SPEC-RN-15: `a-z`, `0-9` e hífen, sem hífen nas pontas ou repetido) | SPEC-DAD-09 | REF-RN-20, 46 |
| SPEC-RN-21 | Site público só com evento `PUBLICADO` ou `ENCERRADO`; rascunho responde "não encontrado" | SPEC-API-30 | REF-RN-23, D15 |
| SPEC-RN-22 | Um tema (`PADRAO`), gravado no evento | SPEC-DAD-01 | REF-RN-24 |
| SPEC-RN-23 | Nome, sobrenome, e-mail e aceite de privacidade obrigatórios | SPEC-API-31 | REF-RN-25, D18 |
| SPEC-RN-24 | Uma inscrição por e-mail e evento, sem diferenciar maiúsculas; o mesmo e-mail pode se inscrever em vários eventos | SPEC-DAD-07 | REF-RN-28, D3 |
| SPEC-RN-25 | Vagas nunca excedidas; a vaga é ocupada sem confirmação de e-mail e não há cancelamento | SPEC-DAD-03, 07 | REF-RN-27, 37, D11 |
| SPEC-RN-26 | Inscrição nasce `CONFIRMADA`; em modalidade paga grava o valor e `cobrado = false`, informado no site e no e-mail | SPEC-API-31, 32 | REF-RN-30, D7 |
| SPEC-RN-27 | Falha de e-mail não desfaz a inscrição | SPEC-RF-19 | REF-RN-31 |
| SPEC-RN-28 | O link mostra somente aquela inscrição | SPEC-API-32 | REF-RN-32 |
| SPEC-RN-29 | No máximo 100 inscrições por hora por IP. Contam reenvios e tentativas recusadas; requisições mal formadas não contam. Não há limite por destinatário nem limite de convites | SPEC-API-31 | REF-RN-38, 48, D13, D28 |
| SPEC-RN-30 | Na criação rápida, `primeiroNome` e `sobrenome` são obrigatórios (2 a 50, como no registro) | SPEC-API-49 | D20 |
| SPEC-RN-31 | Evento `PUBLICADO` sem endereço do site pode gravá-lo uma única vez; sem período, idem. São independentes. Depois de gravado, valem as travas normais. Evento `ENCERRADO` não preenche | SPEC-API-09, 11 | REF-RN-55, D23 |
| SPEC-RN-32 | Toda prorrogação gravada é uma data futura (posterior a agora) | SPEC-API-09, 10 | REF-RN-53, D24 |
| SPEC-RN-33 | O período só é salvo se o evento tiver data de início | SPEC-API-09, 10 | REF-RN-54, D25 |
| SPEC-RN-34 | A imagem de capa pode ser trocada, nunca removida: `capaImagemId` nulo ou omitido na edição mantém a capa atual | SPEC-API-17, 24 | D26 |
| SPEC-RN-35 | Cores do design em `#RRGGBB` (validadas no domínio) e foco do banner de 0 a 100; banner de design de até 5 MB e do mesmo evento; edição do design bloqueada só em evento encerrado | SPEC-RF-26, SPEC-API-50 | D26 |
| SPEC-RN-36 | `template` ausente no `PUT` assume `MODERNO`; presente e diferente de `MODERNO` (sem diferenciar maiúsculas) é recusado com `400 ERRO_VALIDACAO`. Todo evento novo nasce com `MODERNO` | SPEC-RF-27, SPEC-API-51 | — |

Substituem em SPEC-EVT-BE-001: SPEC-RN-09 (só o dono), SPEC-RN-10 (somente leitura total do encerrado, para notícias, páginas e revogação), SPEC-RN-13 (modalidades após publicar), SPEC-RN-03 (dois itens novos no checklist) e SPEC-RF-01/SPEC-QA-12 (nome e sobrenome passam a ser coletados na criação rápida; o checklist não ganha `NOME_ORGANIZADOR`, como no código atual).

---

## 5. Requisitos não funcionais técnicos

| ID | Requisito | Critério mensurável | Origem (PRD) |
| :--- | :--- | :--- | :--- |
| SPEC-RNF-01 | Datas recebidas em ISO-8601 com deslocamento, gravadas e devolvidas em UTC; CSV e e-mails em America/Sao_Paulo | Teste de fronteira: 31/12 23:30 (São Paulo) = `2027-01-01T02:30:00Z` e sai como `31/12/2026 23:30` | PRD-RNF-01 |
| SPEC-RNF-02 | Conteúdo sanitizado no servidor | Corpus com `<script>`, `on*=`, `javascript:`, `<iframe>`, `<svg>` e `style` não deixa nenhum deles no valor gravado | PRD-RNF-02 |
| SPEC-RNF-03 | Tokens de convite e inscrição únicos e criptográficos | Ao menos 256 bits (`SecureRandom` ou HMAC-SHA256 com semente aleatória); banco guarda só SHA-256 (e a semente, inútil sem o segredo) | PRD-RNF-03 |
| SPEC-RNF-04 | Vagas consistentes | 20 inscrições simultâneas com 1 vaga, em PostgreSQL: exatamente 1 `201`, 19 `MODALIDADE_ESGOTADA`, `vagas_ocupadas = 1` | PRD-RNF-04 |
| SPEC-RNF-05 | Limite de abuso | A 101ª tentativa em 1 h do mesmo IP retorna `429` com `Retry-After`, mesmo com envios paralelos | PRD-RNF-05 |
| SPEC-RNF-06 | LGPD | 100% das inscrições com `aceite_privacidade_em` e versão; não membro recebe `404` em lista e CSV | PRD-RNF-06 |
| SPEC-RNF-07 | Criação simples | Notícia e página criadas com apenas `titulo` e `conteudo` | PRD-RNF-09 |
| SPEC-RNF-08 | Contratos em português | Nenhum campo, status ou código novo em inglês | PRD-RNF-10 |

PRD-RNF-07 (WCAG) e PRD-RNF-08 (responsivo) são do front; o back apenas preserva `alt` das imagens.

---

## 6. Arquitetura e decisões

### SPEC-DEC-01 — Tudo no `modulo-evento`, com portas para identidade e e-mail

- **Contexto:** equipe, site e inscrição dependem do evento; contas e SMTP estão no `modulo-autenticacao`.
- **Decisão:** implementar no `modulo-evento` (schema `evento`), com o padrão hexagonal atual. Em `modulo-utilitario/contrato`: `PortaContaConvidado` (nova: verificar e-mail existente sem diferenciar maiúsculas; criar conta `PARTICIPANTE` verificada), `PortaNotificacaoEmail` (nova: convite e inscrição) e `PortaIdentidadeUsuario.IdentidadeUsuario` estendida com `email`. Adaptadores no `modulo-autenticacao`, reaproveitando `JavaMailSender`, `ConfiguracaoEmail` e `PortaEmissaoSessao`.
- **Alternativas consideradas:** módulos `modulo-site` e `modulo-inscricao` (rejeitado: exigem portas para quase todo dado do evento); vínculo de equipe no `modulo-autenticacao` (rejeitado: é dado do evento).
- **Consequências:** `modulo-evento` cresce. A alteração do módulo, os contratos novos e o CORS foram autorizados (SPEC-QA-18; `RULES.md` §1 e §5.2). `PortaTokenConvite` e o stub ficam como estão; o campo `tokenCoorganizador` de `/registrar` continua sem efeito.
- **Projetos afetados:** back-econference.

### SPEC-DEC-02 — Vínculo por evento consultado a cada requisição

- **Contexto:** `PapelUsuario` é global; a revogação precisa valer na próxima requisição (REF-RN-01).
- **Decisão:** o vínculo é a linha de `convites_organizador` com situação `ACEITO`. Um `ServicoAcessoEvento` oferece `exigirOrganizador(eventoId)` e `exigirPrincipal(eventoId)`, consultando o banco sem cache e sem claim no JWT. Não membro recebe `404`; convidado em ação exclusiva recebe `403 ACESSO_NEGADO`. `ADMINISTRADOR` não ganha acesso novo.
- **Alternativas consideradas:** papel global `CO_ORGANIZADOR` (rejeitado: não delimita o evento e exigiria limpar na revogação); tabela de membros separada dos convites (rejeitado: duplica estado).
- **Consequências:** uma consulta a mais por operação. Requisição já em andamento no instante da revogação pode terminar.
- **Projetos afetados:** back-econference, front-econference (usa `papelNoEvento`).

### SPEC-DEC-03 — Token de convite aleatório, só o hash

- **Contexto:** o link dá acesso de gestão.
- **Decisão:** 32 bytes de `SecureRandom` em Base64 URL; gravar só o SHA-256 (mesmo método de `FiltroAutenticacaoJwt.hashToken`). Cada envio gera token novo e invalida o anterior; o reenvio renova o prazo. `EXPIRADO` é derivado (`PENDENTE` com `expira_em` no passado **ou** evento `ENCERRADO`), sem tarefa agendada; assim vale também para o encerramento automático.
- **Alternativas consideradas:** `UUID` em texto claro, como `tokens_verificacao_email` (rejeitado: vazamento do banco entrega os links).
- **Consequências:** link antigo de convite reenviado responde `CONVITE_INVALIDO`.
- **Projetos afetados:** back-econference.

### SPEC-DEC-04 — Link de inscrição reproduzível sem guardar o token

- **Contexto:** D12 manda reenviar o link; guardando só o hash, o token bruto não pode ser recuperado.
- **Decisão:** ao inscrever, gerar `token_semente` (32 bytes aleatórios) e calcular `token = Base64URL(HMAC-SHA256(segredo, token_semente))`. Gravar semente e SHA-256 do token. No reenvio, recalcular: **o link é o mesmo**. Segredo em `app.inscricao.token-segredo` (`INSCRICAO_TOKEN_SEGREDO`). Valor padrão fictício **somente no ambiente de desenvolvimento** (`application-local.yml`; os testes definem o seu em `application-test.yml`); nos demais perfis a aplicação não sobe sem ele (REF-RN-49).
- **Alternativas consideradas:** novo token a cada reenvio (rejeitado: terceiro que conheça o e-mail invalidaria o link já recebido); vários tokens por inscrição (rejeitado: linhas crescem a cada reenvio); token em texto claro ou cifrado (rejeitado: mais exposição sem ganho sobre o HMAC).
- **Consequências:** banco vazado não revela links sem o segredo. Trocar o segredo mantém os links antigos válidos (lookup pelo hash), mas o próximo reenvio precisa regravar o hash, invalidando o link anterior daquela inscrição. O link não expira (não há regra de expiração).
- **Projetos afetados:** back-econference.

### SPEC-DEC-05 — Vagas por contador com atualização condicional

- **Contexto:** REF-RN-27; há inscrição concorrente com desativação, encerramento e prorrogação.
- **Decisão:** coluna `vagas_ocupadas` na modalidade, mapeada na entidade com `insertable=false, updatable=false` (o `save` do organizador não a sobrescreve). Na transação da inscrição: (1) travar o evento em modo compartilhado (`PESSIMISTIC_READ`); (2) checar e-mail já inscrito; (3) checar status e período; (4) `UPDATE ... SET vagas_ocupadas = vagas_ocupadas + 1 WHERE id = ? AND evento_id = ? AND ativa AND vagas_ocupadas < quantidade`; (5) inserir a inscrição. Zero linhas em (4): reconsultar o e-mail (corrida do mesmo e-mail na última vaga) e só então responder esgotada ou indisponível.
- **Alternativas consideradas:** `COUNT(*)` com `SELECT FOR UPDATE` (correto, porém conta a cada inscrição); isolamento `SERIALIZABLE` (exige repetição); `@Version` (falhas sob disputa).
- **Consequências:** inscrições da mesma modalidade são serializadas pelo lock de linha, só até o commit. Violação de `UNIQUE (evento_id, email)` desfaz o incremento e segue o caminho de duplicidade.
- **Projetos afetados:** back-econference.

### SPEC-DEC-06 — Lock no evento em toda mutação do evento

- **Contexto:** `Evento` é salvo com todas as colunas; com dois organizadores, um `save` atrasado pode sobrescrever status ou dados (ex.: prorrogação concorrente com o encerramento devolvendo `PUBLICADO`).
- **Decisão:** publicar, encerrar, `PUT` do evento, logo, período, site, modalidades e convites (inclusive ativação e aceite) carregam o evento com `PESSIMISTIC_WRITE`. Ordem de locks: evento, depois modalidade. As atualizações condicionais existentes permanecem.
- **Alternativas consideradas:** `@Version` (muda o contrato de "última escrita vence" de SPEC-EVT-BE-001); `@DynamicUpdate` (não protege as regras lidas antes da escrita).
- **Consequências:** escritas do mesmo evento são serializadas; corrige também a corrida já possível hoje.
- **Projetos afetados:** back-econference.

### SPEC-DEC-07 — Reserva de endereço em tabela própria

- **Contexto:** unicidade só entre publicados e encerrados, com concorrência na publicação; a mesma migração roda em H2, que não tem índice parcial.
- **Decisão:** `eventos.endereco_site` guarda a escolha (pode repetir entre rascunhos). Na transação de publicação, inserir em `enderecos_publicados (endereco PK)` por `INSERT` nativo, a partir da linha do evento já travada. Violação da PK desfaz a publicação: `409 ENDERECO_INDISPONIVEL`. A API normaliza (trim e minúsculas) antes de validar e gravar. A consulta pública do site usa essa tabela, então rascunho dá `404`.
- **Alternativas consideradas:** índice único parcial (não roda em H2); só checar antes de gravar (corrida); coluna gerada (sintaxe não portável). `JpaRepository.save` com chave atribuída é proibido aqui, pois faria `merge` sobre a reserva alheia.
- **Consequências:** uma tabela a mais; a reserva é permanente (não há despublicação).
- **Projetos afetados:** back-econference.

### SPEC-DEC-08 — E-mail após o commit, assíncrono

- **Contexto:** REF-RN-31. `OuvinteEmailVerificacao` já usa `AFTER_COMMIT`; `AdaptadorEnvioEmailSpring` é `@Async` e só captura `MessagingException`.
- **Decisão:** o serviço publica evento de aplicação; um ouvinte no `modulo-evento` (`@Async` + `AFTER_COMMIT`) chama `PortaNotificacaoEmail`, que é síncrona e propaga falhas (inclusive `MailException`). O ouvinte grava `email_enviado_em` e registra sucesso ou falha. No caminho de duplicidade o serviço **retorna um resultado**, sem lançar exceção dentro da transação (senão o `AFTER_COMMIT` não dispara). Valores nos modelos HTML passam por `HtmlUtils.htmlEscape` (`ModelosEmail` hoje não escapa).
- **Alternativas consideradas:** envio síncrono (atrasa a resposta e acopla ao SMTP); fila persistente/outbox (mais robusto, sem necessidade comprovada no MVP).
- **Consequências:** reinício perde envios pendentes. Recuperação: o participante repete a inscrição; o principal reenvia o convite.
- **Projetos afetados:** back-econference.

### SPEC-DEC-09 — Sanitização com OWASP Java HTML Sanitizer

- **Contexto:** REF-RN-21, RF-11; site público sem moderação.
- **Decisão:** adicionar `com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer` ao `modulo-evento` (versão fixada na slice). Sanitizar na escrita e gravar o resultado. Permitidos: `h2`, `h3`, `h4`, `p`, `br`, `strong`, `b`, `em`, `i`, `ul`, `ol`, `li`, `a[href]` (`http`, `https`, `mailto`, com `rel="noopener noreferrer nofollow"`) e `img[src, alt]` com `src` exatamente `/api/v1/imagens/{uuid}` de imagem do próprio evento. Todo o resto é removido. Títulos são texto puro, que o front deve escapar.
- **Alternativas consideradas:** jsoup `Safelist` (viável; o OWASP foi preferido por ser construído como sanitizador de política); regex própria (rejeitado); Markdown (não casa com o editor básico pedido); sanitizar só no front (viola REF-RN-21).
- **Consequências:** nova dependência, aprovada (SPEC-QA-18). O limite de 100.000 caracteres é medido na saída sanitizada. Imagens externas são bloqueadas (evita rastreamento). Mudança de política não reprocessa conteúdo antigo.
- **Projetos afetados:** back-econference, front-econference (o editor usa o mesmo subconjunto).

### SPEC-DEC-10 — Imagens em disco local, como o logo

- **Contexto:** `ServicoArmazenamentoLogo` já valida magic bytes e grava com nome UUID.
- **Decisão:** mesmo mecanismo, diretório `app.site.imagens.diretorio` (`SITE_IMAGENS_DIRETORIO`, padrão `./armazenamento/imagens`), PNG, JPEG ou WebP até 10 MB (mesmos limites do logo; o PRD não define). Leitura pública por `GET /imagens/{id}` (UUID), em qualquer status, como o logo, para funcionar no editor e na prévia.
- **Alternativas consideradas:** BLOB no banco; object storage (infraestrutura inexistente); leitura autenticada para rascunhos (duas URLs no mesmo HTML).
- **Consequências:** quem tiver o UUID vê imagem de rascunho. Imagens sem referência não são removidas nesta fase. Não escala para várias instâncias.
- **Projetos afetados:** back-econference.

### SPEC-DEC-11 — Rotas públicas e transporte de tokens

- **Contexto:** `FiltroLogMdc` registra a URI (não a query nem o corpo); os controladores usam o prefixo `/api/v1` e `ControladorEvento` nomeia ações como substantivo (`/publicacao`).
- **Decisão:** site público em `/api/v1/site/{endereco}`. Tokens vão no **corpo** de `POST`, nunca no caminho da API. Links dos e-mails usam fragmento: `{app.email.base-url}/convite#token=...` e `{app.email.base-url}/inscricao#token=...` (o fragmento não chega a logs de servidor nem a `Referer`). Imagens ficam em `/api/v1/imagens`, fora de `/site`, para não colidir com endereços.
- **Alternativas consideradas:** `?token=` como em `/verify-email` (fica em logs de acesso); `GET /inscricoes/{token}` (token em log).
- **Consequências:** consultas por token exigem CSRF, como todo `POST`.
- **Projetos afetados:** back-econference, front-econference.

### SPEC-DEC-12 — Limite de inscrições conta toda tentativa bem formada

- **Contexto:** REF-RN-38 cita robôs, disparo de e-mails e teste de quem está inscrito; o reenvio não cria inscrição.
- **Decisão:** chave `inscricao:{IP}`, 100 por hora, contando toda requisição interpretável (criada, duplicada/reenvio ou recusada por validação de campo ou regra de negócio), antes da validação de campos, como `ControladorCriacaoRapida`. Requisição mal formada (JSON inválido, tipo incompatível ou UUID inválido) não chega ao controlador e não conta (REF-RN-48). `ServicoLimiteTaxa` ganha operação atômica verificar-e-registrar. IP = `request.getRemoteAddr()`; atrás de proxy, configurar `server.forward-headers-strategy` apenas para proxy confiável.
- **Alternativas consideradas:** contar só inscrições criadas (deixa o reenvio ilimitado: bombardeio de e-mail); confiar em `X-Forwarded-For` direto (forjável).
- **Consequências:** mais restrito que "100 inscrições" (SPEC-QA-08, resolvida). Muitos usuários atrás do mesmo NAT dividem o limite. Contador zera no reinício. Não há limite por destinatário (D28).
- **Projetos afetados:** back-econference.

### SPEC-DEC-13 — Migração `V2`, sem reescrever a `V1`

- **Contexto:** a `V1` pode ser reescrita enquanto não houver ambiente real, mas já está aplicada nos bancos de desenvolvimento.
- **Decisão:** criar `V2__site_inscricao_equipe.sql`, aditiva e portável entre PostgreSQL e H2 (um `ALTER TABLE` por coluna; sem índice parcial; `VARCHAR(100000)` em vez de `TEXT`, por causa do `ddl-auto: validate` no H2).
- **Alternativas consideradas:** reescrever a `V1`, como permite `docs-agents/database.md` (obriga recriar bancos, sem ganho).
- **Consequências:** atualizar a tabela de migrações de `docs-agents/database.md`.
- **Projetos afetados:** back-econference.

### SPEC-DEC-14 — Ativação cria conta `PARTICIPANTE` e já abre sessão

- **Contexto:** REF-RN-05 e PRD-JRN-01.
- **Decisão:** conta com papel `PARTICIPANTE`, `emailVerificado = true` (o token prova a posse do e-mail), e-mail em minúsculas; conta, aceite, auditoria e sessão na mesma transação; cookie `auth_token` após o commit, como em `criacao-rapida`. Senha: 8 a 100 caracteres e no máximo 72 bytes (regra de `ControladorCriacaoRapida`); nomes: 2 a 50 (`RequisicaoRegistro`).
- **Alternativas consideradas:** `POST /registrar` com `tokenCoorganizador` (não marca verificado nem vincula); exigir login depois da ativação.
- **Consequências:** `GET /eventos` precisa valer para quem não é `ORGANIZADOR` (já não exige o papel); o front não pode esconder "Meus Eventos" por papel.
- **Projetos afetados:** back-econference, front-econference.

### SPEC-DEC-15 — CSV e limites técnicos de entrada

- **Contexto:** PRD não define formato de arquivo nem tamanhos.
- **Decisão:** CSV UTF-8 com BOM, separador `;`, fim de linha CRLF, todos os campos entre aspas; célula iniciada por `=`, `+`, `-`, `@`, TAB ou CR recebe `'` na frente. Limites: título de notícia/página 1–200; conteúdo até 100.000 (medido após sanitizar); endereço de página 1–60, no formato de SPEC-RN-20; nomes de participante 2–50 sem caracteres de controle. Handlers novos devolvem `400 ERRO_VALIDACAO` para JSON malformado e parâmetro ou UUID inválido (hoje caem em `500` no `ManipuladorExcecoesGlobal`).
- **Alternativas consideradas:** separador `,` (Excel pt-BR abre em uma coluna); XLSX (dependência nova, não pedido).
- **Consequências:** o handler muda também o comportamento de rotas existentes (de `500` para `400`).
- **Projetos afetados:** back-econference.

### SPEC-DEC-16 — Preenchimento único em evento já publicado

- **Contexto:** D23; publicar passa a exigir endereço e período, então só eventos anteriores a esta entrega podem estar publicados sem eles.
- **Decisão:** a ausência do valor é o próprio marcador. Em `PUBLICADO`, `PUT .../site` é aceito só com `endereco_site` nulo, grava o endereço e insere a reserva em `enderecos_publicados` na mesma transação (SPEC-DEC-07); `PUT .../periodo-inscricao` é aceito só sem período gravado e exige `inicio` e `termino`, para não consumir a única gravação com um período incompleto. Ambos sob o lock de SPEC-DEC-06.
- **Alternativas consideradas:** coluna marcando evento legado ou backfill na `V2` (rejeitados: estado extra sem ganho; não há valor a inferir).
- **Consequências:** nenhuma coluna nova. Evento legado `ENCERRADO` segue somente leitura e sem site.
- **Projetos afetados:** back-econference, front-econference.

### Visão da solução

```
Visitante/Participante ─▶ /api/v1/site/{endereco}/**, /inscricoes/consulta      (novo, público)
Convidado              ─▶ /api/v1/convites/**                                  (novo)
Organizadores          ─▶ /api/v1/eventos/{id}/**                              (existente + novo)
                              │
modulo-evento:  controladores ─▶ serviços ─▶ ServicoAcessoEvento (novo) ─▶ schema evento
                              │ (AFTER_COMMIT, @Async) ouvinte de e-mail (novo)
modulo-utilitario/contrato:   PortaContaConvidado, PortaNotificacaoEmail (novas),
                              PortaIdentidadeUsuario (+email), PortaEmissaoSessao
modulo-autenticacao:          adaptadores ─▶ usuarios, sessões, SMTP
```

**Alterado:** `ConfiguracaoSeguranca` (rotas públicas; `Content-Disposition` exposto no CORS, também em `ConfiguracaoCors`), `Evento`, `ModalidadeInscricao`, `ChecklistPublicacao`, serviços de evento, `ServicoAdministracaoRascunhos`, `ServicoLimiteTaxa`, `ManipuladorExcecoesGlobal` (códigos novos; `413` de imagem com `IMAGEM_TAMANHO_EXCEDIDO` — hoje todo excesso responde `LOGO_TAMANHO_EXCEDIDO`), `application.yml`; criação rápida (`RequisicaoCriacaoRapida`, `ControladorCriacaoRapida`, `ComandoCriacaoRapida`, `ServicoCriacaoRapida`, `PortaCriacaoContaOrganizador` e `AdaptadorCriacaoContaOrganizador`).

---

## 7. Modelo de dados

Schema `evento`. Instantes em `TIMESTAMP WITH TIME ZONE`. Novas entidades herdam `EntidadeBase` (`id`, `criado_em`, `atualizado_em`), salvo indicação.

| ID | Entidade ou mudança | Tipo | Campos relevantes | Migração |
| :--- | :--- | :--- | :--- | :--- |
| SPEC-DAD-01 | `eventos` | alterada | `tema_site VARCHAR(20) NOT NULL DEFAULT 'PADRAO'` (distinto de `tema`, o assunto); `inscricao_inicio_utc`, `inscricao_termino_utc`, `inscricao_prorrogacao_utc` nulos | V2 |
| SPEC-DAD-02 | índice de membros | nova | `convites_organizador (usuario_id, situacao)` | V2 |
| SPEC-DAD-03 | `modalidades_inscricao` | alterada | `vagas_ocupadas INTEGER NOT NULL DEFAULT 0`, CHECK `0 <= vagas_ocupadas <= quantidade` | V2 |
| SPEC-DAD-04 | `eventos.endereco_site` | alterada | `VARCHAR(60)` nulo, sem unicidade | V2 |
| SPEC-DAD-05 | `enderecos_publicados` | nova (sem `EntidadeBase`) | `endereco VARCHAR(60)` PK; `evento_id` UNIQUE FK `eventos` ON DELETE CASCADE | V2 |
| SPEC-DAD-06 | `convites_organizador` | nova | `evento_id` FK CASCADE; `email VARCHAR(255)` minúsculo; `usuario_id` FK `autenticacao.usuarios` nulo; `situacao` CHECK (`PENDENTE`, `ACEITO`, `REVOGADO`); `hash_token VARCHAR(64)` UNIQUE; `convidado_em`, `enviado_em`, `expira_em`; `aceito_em`, `revogado_em` nulos; UNIQUE `(evento_id, email)` | V2 |
| SPEC-DAD-07 | `inscricoes` | nova | `evento_id` FK; `modalidade_id` FK; `primeiro_nome`, `sobrenome VARCHAR(50)`; `email VARCHAR(255)` minúsculo; `situacao` CHECK (`CONFIRMADA`); `valor NUMERIC(12,2)` nulo se gratuita; `cobrado BOOLEAN NOT NULL DEFAULT FALSE`; `aceite_privacidade_em NOT NULL`; `versao_politica VARCHAR(20) NOT NULL`; `token_semente VARCHAR(64)`; `hash_token VARCHAR(64)` UNIQUE; `email_enviado_em` nulo; UNIQUE `(evento_id, email)`; índice `(evento_id, criado_em)` | V2 |
| SPEC-DAD-08 | `noticias` | nova | `evento_id` FK CASCADE; `titulo VARCHAR(200)`; `conteudo VARCHAR(100000)`; `capa_imagem_id` FK `imagens_site` ON DELETE SET NULL; `situacao` CHECK (`RASCUNHO`, `PUBLICADA`); `publicada_em` nulo; `criado_por` UUID | V2 |
| SPEC-DAD-09 | `paginas` | nova | como `noticias`, mais `endereco VARCHAR(60)` e `ordem INTEGER`; UNIQUE `(evento_id, endereco)` | V2 |
| SPEC-DAD-10 | `imagens_site` | nova | `evento_id` FK CASCADE; `arquivo VARCHAR(100)`; `tipo_midia VARCHAR(20)`; `tamanho BIGINT`; `criado_por` UUID | V2 |
| SPEC-DAD-11 | `auditoria_equipe` | nova (sem `EntidadeBase`) | `id`; `evento_id`, `convite_id`, `ator_usuario_id` UUID **sem FK** (sobrevive à exclusão); `acao` (`CONVIDADO`, `REENVIADO`, `ACEITO`, `REVOGADO`); `email_alvo`; `ocorrido_em`. Só inserção | V2 |
| SPEC-DAD-12 | `evento.eventos` | colunas `design_*` | `design_cor_primaria`, `design_cor_secundaria`, `design_cor_texto`, `design_cor_fundo` VARCHAR(7) com padrão; `design_banner_imagem_id` UUID com FK para `imagens_site` (`ON DELETE SET NULL`); `design_banner_foco_x/y` INTEGER 0–100; quatro `design_mostrar_*` BOOLEAN e quatro `design_ordem_*` INTEGER (padrão 0, 1, 2, 3). Uma instrução `ALTER` por coluna (compatível com H2 e PostgreSQL) | V5, V7 |
| SPEC-DAD-14 | `evento.eventos` | colunas `conteudo_*` | `conteudo_headline` VARCHAR(200), `conteudo_subheadline` VARCHAR(300), `conteudo_sobre` e `conteudo_objetivos` VARCHAR(5000), `conteudo_contato_email` VARCHAR(254), `conteudo_contato_telefone` VARCHAR(30), `conteudo_meta_descricao` VARCHAR(300), `conteudo_rodape` VARCHAR(500); todas anuláveis | V7 |
| SPEC-DAD-13 | `evento.eventos` | coluna `design_template` | `design_template VARCHAR(20) NOT NULL DEFAULT 'MODERNO'`; `CHECK (design_template IN ('MODERNO'))`, ampliável em migração futura quando houver mais templates | V6 |

Relacionamentos: `eventos` 1—N convites, inscrições, notícias, páginas e imagens; 1—0..1 reserva de endereço; `modalidades_inscricao` 1—N inscrições (modalidade não é excluída). Sem backfill: eventos já publicados ficam sem endereço e sem período até o preenchimento único (SPEC-DEC-16). A criação rápida usa as colunas `primeiro_nome` e `sobrenome` já existentes; contas antigas sem nome não são alteradas.

---

## 8. Contratos de interface

### 8.1. Convenções

- Prefixo `/api/v1`. JSON; instantes ISO-8601 (saída em UTC `Z`); UUIDs em texto; campos sem valor vêm `null`.
- Erro: `RespostaErro { "mensagem", "codigo", "detalhes" }`. Em `ERRO_VALIDACAO`, `detalhes` é `{ "campo": "mensagem" }`.
- **CSRF:** obrigatório em todo `POST`, `PUT` e `DELETE`, **inclusive públicos**. Obter em `GET /autenticacao/csrf` (`{ "cabecalho": "X-XSRF-TOKEN", "token": "..." }`) e enviar o `token` **do corpo** no cabeçalho, com o cookie `XSRF-TOKEN` (`withCredentials: true`). `GET` não exige.
- **Acesso:** `Público`; `Autenticado` (cookie `auth_token`); `Organizador` (principal ou convidado aceito **daquele evento**); `Principal`. Não membro: `404 NAO_ENCONTRADO`. Convidado em rota `Principal`: `403 ACESSO_NEGADO`.
- Erros comuns, omitidos na tabela: `400 ERRO_VALIDACAO`, `401 NAO_AUTENTICADO` (rotas não públicas), `403 CSRF_INVALIDO` (escritas), `404 NAO_ENCONTRADO`, `500 ERRO_INTERNO`.
- Paginação: `?pagina=0&tamanho=20` (máximo 50); resposta `{ itens, pagina, tamanho, totalItens, totalPaginas }`, como `PaginaEventosResposta`. Ordenação fixa, sem parâmetro.
- `logoUrl`, `url` e `capaImagemUrl` são caminhos relativos à origem da API (como hoje).

### 8.2. Endpoints

| ID | Tipo | Identificação | Entrada | Saída | Erros previstos |
| :--- | :--- | :--- | :--- | :--- | :--- |
| SPEC-API-01 | REST Principal | `GET /eventos/{eventoId}/equipe` | — | `200 { itens: [Convite] }`, por `convidadoEm` desc | `403` |
| SPEC-API-02 | REST Principal, CSRF | `POST /eventos/{eventoId}/equipe/convites` | `email` (obrigatório, e-mail, ≤255) | `201 Convite` (também ao reutilizar convite `EXPIRADO` ou `REVOGADO`: novo token, `convidadoEm` e `enviadoEm` atuais, `aceitoEm` e `revogadoEm` nulos) | `409 CONVITE_JA_ATIVO`, `409 CONVITE_PROPRIO_EMAIL`, `409 EVENTO_ENCERRADO` |
| SPEC-API-03 | REST Principal, CSRF | `POST /eventos/{eventoId}/equipe/convites/{conviteId}/reenvio` | — | `200 Convite`. Aceita `PENDENTE` e `EXPIRADO` | `409 CONVITE_SITUACAO_INVALIDA` (`ACEITO` ou `REVOGADO`), `409 EVENTO_ENCERRADO` |
| SPEC-API-04 | REST Principal, CSRF | `POST /eventos/{eventoId}/equipe/convites/{conviteId}/revogacao` | — | `200 Convite` (`REVOGADO`); vale para `PENDENTE`, `ACEITO`, `EXPIRADO`, inclusive em evento encerrado | `409 CONVITE_SITUACAO_INVALIDA` (já revogado) |
| SPEC-API-05 | REST Público, CSRF | `POST /convites/consulta` | `token` | `200 { nomeEvento, email, situacao: PENDENTE\|ACEITO, expiraEm, possuiConta }` | `400 CONVITE_INVALIDO` (desconhecido, revogado ou expirado, inclusive pendente de evento encerrado) |
| SPEC-API-06 | REST Público, CSRF | `POST /convites/ativacao` | `token`, `primeiroNome` e `sobrenome` (2–50), `senha` (8–100, ≤72 bytes) | `201 { eventoId, usuario }` (`usuario` como em `criacao-rapida`) + cookie `auth_token` | `400 CONVITE_INVALIDO`, `409 EMAIL_JA_CADASTRADO` (entrar e usar SPEC-API-07), `409 CONVITE_JA_ACEITO` |
| SPEC-API-07 | REST Autenticado, CSRF | `POST /convites/aceite` | `token` | `200 { eventoId, nomeEvento }` | `400 CONVITE_INVALIDO`, `403 CONVITE_OUTRO_EMAIL`, `409 CONVITE_JA_ACEITO` |
| SPEC-API-08 | REST Organizador | `GET /eventos/{eventoId}/periodo-inscricao` | — | `200 Periodo` | — |
| SPEC-API-09 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/periodo-inscricao` (substituição total; `RASCUNHO`, ou uma única vez em `PUBLICADO` sem período, SPEC-DEC-16) | `inicio`, `termino`, `prorrogacao` (instantes, anuláveis; `termino` e `prorrogacao` dependem do anterior; em `PUBLICADO`, `inicio` e `termino` obrigatórios) | `200 Periodo` | `400 PERIODO_INVALIDO` (ordem, campo dependente ou obrigatório, ou depois do início do evento; `detalhes` por campo), `400 PRORROGACAO_NO_PASSADO`, `409 EVENTO_SEM_DATA_INICIO` (algum campo informado e evento sem data de início; enviar os três nulos em rascunho é permitido), `409 EVENTO_PUBLICADO_IMUTAVEL` (publicado que já tem período), `409 EVENTO_ENCERRADO` |
| SPEC-API-10 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/periodo-inscricao/prorrogacao` (`RASCUNHO` ou `PUBLICADO`) | `prorrogacao` (obrigatório, futuro) | `200 Periodo` | `400 PERIODO_INVALIDO` (inclusive sem término gravado), `400 PRORROGACAO_NO_PASSADO`, `409 PRORROGACAO_ANTECIPADA` (só em publicado, valor menor que o atual), `409 EVENTO_SEM_DATA_INICIO`, `409 EVENTO_ENCERRADO` |
| SPEC-API-11 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/site` (`RASCUNHO`, ou uma única vez em `PUBLICADO` sem endereço, que é reservado na hora) | `enderecoSite` (anulável só em rascunho; normalizado; SPEC-RN-15) | `200 EventoResposta` | `400 ERRO_VALIDACAO` (formato), `409 ENDERECO_RESERVADO`, `409 ENDERECO_INDISPONIVEL`, `409 EVENTO_PUBLICADO_IMUTAVEL` (publicado que já tem endereço, ou `null` em publicado), `409 EVENTO_ENCERRADO` |
| SPEC-API-12 | REST Organizador | `GET /eventos/{eventoId}/site/endereco/disponibilidade?endereco=` | `endereco` obrigatório | `200 { endereco, disponivel, motivo: null\|FORMATO_INVALIDO\|RESERVADO\|EM_USO }`; a reserva do próprio evento não conta como `EM_USO` | — |
| SPEC-API-13 | REST Organizador | `GET /eventos/{eventoId}/site/endereco/sugestao` | — | `200 { endereco }`: nome sem acentos, em minúsculas, hifenizado, ≤60; completa com `-evento` se curto; sufixo `-2`, `-3`… se reservado ou em uso. Não grava | — |
| SPEC-API-14 | REST Organizador | `GET /eventos/{eventoId}/noticias` | paginação | `200` página de `NoticiaResumo`, `criadoEm` desc | — |
| SPEC-API-15 | REST Organizador, CSRF | `POST /eventos/{eventoId}/noticias` | `titulo`, `conteudo` (HTML), `capaImagemId?` | `201 Noticia` em `RASCUNHO` | `400 ERRO_VALIDACAO` (vazio após sanitizar, mais de 100.000 após sanitizar, capa de outro evento) |
| SPEC-API-16 | REST Organizador | `GET /eventos/{eventoId}/noticias/{noticiaId}` | — | `200 Noticia` | — |
| SPEC-API-17 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/noticias/{noticiaId}` | como API-15; `capaImagemId` nulo ou omitido mantém a capa atual (não há remoção) | `200 Noticia`, mantém a situação | como API-15 |
| SPEC-API-18 | REST Organizador, CSRF | `DELETE /eventos/{eventoId}/noticias/{noticiaId}` | — | `204` | — |
| SPEC-API-19 | REST Organizador, CSRF | `POST /eventos/{eventoId}/noticias/{noticiaId}/publicacao` | — | `200 Noticia` `PUBLICADA` (idempotente); `publicadaEm` mantém a primeira publicação | — |
| SPEC-API-20 | REST Organizador, CSRF | `POST /eventos/{eventoId}/noticias/{noticiaId}/despublicacao` | — | `200 Noticia` `RASCUNHO` (idempotente) | — |
| SPEC-API-21 | REST Organizador | `GET /eventos/{eventoId}/paginas` | — | `200 [PaginaResumo]` por `ordem`, `criadoEm` | — |
| SPEC-API-22 | REST Organizador, CSRF | `POST /eventos/{eventoId}/paginas` | `titulo`, `conteudo`, `capaImagemId?`, `endereco?` (1–60, SPEC-RN-20, normalizado como o do evento; omitido: gerado do título, com sufixo se repetido ou reservado, e `pagina` se o título não gerar caractere válido), `ordem?` (≥0; padrão: fim) | `201 Pagina` em `RASCUNHO` | como API-15; `400 ERRO_VALIDACAO` (formato do endereço), `409 ENDERECO_PAGINA_EM_USO`, `409 ENDERECO_PAGINA_RESERVADO` (endereço informado) |
| SPEC-API-23 | REST Organizador | `GET /eventos/{eventoId}/paginas/{paginaId}` | — | `200 Pagina` | — |
| SPEC-API-24 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/paginas/{paginaId}` | como API-22; `endereco` e `ordem` omitidos mantêm o atual; `capaImagemId` nulo ou omitido mantém a capa | `200 Pagina` | como API-22 |
| SPEC-API-25 | REST Organizador, CSRF | `DELETE /eventos/{eventoId}/paginas/{paginaId}` | — | `204` | — |
| SPEC-API-26 | REST Organizador, CSRF | `POST /eventos/{eventoId}/paginas/{paginaId}/publicacao` | — | `200 Pagina` | — |
| SPEC-API-27 | REST Organizador, CSRF | `POST /eventos/{eventoId}/paginas/{paginaId}/despublicacao` | — | `200 Pagina` | — |
| SPEC-API-28 | REST Organizador, CSRF | `PUT /eventos/{eventoId}/paginas/ordem` | `paginaIds`: todos os IDs do evento, sem repetição, na ordem desejada | `200 [PaginaResumo]` | `400` |
| SPEC-API-29 | REST Organizador, CSRF | `POST /eventos/{eventoId}/imagens` (`multipart/form-data`, parte `arquivo`) | PNG, JPEG ou WebP (pelo conteúdo), ≤10 MB | `201 { id, url, tipoMidia, tamanho }` | `400 IMAGEM_TIPO_INVALIDO`, `413 IMAGEM_TAMANHO_EXCEDIDO` |
| SPEC-API-30 | REST Público | `GET /site/{endereco}` (endereço sem diferenciar maiúsculas) | — | `200 Site` | `404` (inexistente ou rascunho) |
| SPEC-API-31 | REST Público, CSRF | `POST /site/{endereco}/inscricoes` | `modalidadeId`, `primeiroNome`, `sobrenome` (2–50), `email` (≤255), `aceitePrivacidade` (deve ser `true`) | `201 InscricaoCriada` (sem token) | `409 EMAIL_JA_INSCRITO` (checado depois do período e da existência de vaga no evento, e antes da modalidade escolhida), `409 INSCRICOES_NAO_ABERTAS` (antes do início ou sem período), `409 INSCRICOES_ENCERRADAS` (período ou evento encerrado), `409 MODALIDADE_INDISPONIVEL` (inativa ou de outro evento), `409 MODALIDADE_ESGOTADA`, `429 LIMITE_TENTATIVAS_EXCEDIDO` + `Retry-After` |
| SPEC-API-32 | REST Público, CSRF | `POST /inscricoes/consulta` | `token` | `200 InscricaoDetalhe` | `404 NAO_ENCONTRADO` |
| SPEC-API-33 | REST Organizador | `GET /eventos/{eventoId}/inscricoes` | paginação | `200` página de `Inscrito`, `inscritoEm` desc | — |
| SPEC-API-34 | REST Organizador | `GET /eventos/{eventoId}/inscricoes/exportacao` | — | `200 text/csv; charset=UTF-8`, `Content-Disposition: attachment; filename="inscritos-{enderecoSite ou eventoId}.csv"`; todos os inscritos, `inscritoEm` asc; colunas `Nome;Sobrenome;E-mail;Modalidade;Data da inscrição` (`dd/MM/yyyy HH:mm`, São Paulo); sem inscritos, só o cabeçalho (SPEC-DEC-15) | — |
| SPEC-API-35 | REST alterado | `GET /eventos/{eventoId}/checklist` (Organizador) e `POST /eventos/{eventoId}/publicacao` (Principal, CSRF) | — | Itens novos `ENDERECO_SITE` (ausente, inválido, reservado ou já em uso por outro evento) e `PERIODO_INSCRICAO` (SPEC-RN-13). Formato inalterado; não há item de nome do organizador | `409 CHECKLIST_INCOMPLETO` (`detalhes` = itens pendentes), `409 ENDERECO_INDISPONIVEL` (corrida), `403` |
| SPEC-API-36 | REST alterado | `GET /eventos` (Autenticado) | paginação | Inclui eventos com vínculo `ACEITO`; itens ganham `enderecoSite` e `papelNoEvento` | — |
| SPEC-API-37 | REST alterado | Respostas com `EventoResposta`: `POST /eventos`, `GET`/`PUT /eventos/{id}`, logo, publicação, encerramento | — | Ganham `enderecoSite`, `temaSite`, `papelNoEvento` | — |
| SPEC-API-38 | REST alterado | Demais rotas de gestão: `GET`/`PUT /eventos/{id}`, `POST /eventos/{id}/logo`, `GET`/`POST`/`PUT .../modalidades` (Organizador); `POST .../encerramento` (Principal) | — | Permissão conforme SPEC-SEG-02. `ModalidadeResposta` ganha `vagasOcupadas`; em publicado, `PUT` aceita mudar `ativa` e aumentar `quantidade` | `409 EVENTO_PUBLICADO_IMUTAVEL`, `409 EVENTO_ENCERRADO`, `403` |
| SPEC-API-39 | REST Público | `GET /imagens/{imagemId}` | — | `200` binário com `Content-Type` da imagem | `404` |
| SPEC-API-40 | REST Público | `GET /site/{endereco}/noticias` | paginação | `200` página de `{ id, titulo, capaImagemUrl, publicadaEm }`, só `PUBLICADA`, `publicadaEm` desc | `404` |
| SPEC-API-41 | REST Público | `GET /site/{endereco}/noticias/{noticiaId}` | — | `200 { id, titulo, conteudo, capaImagemUrl, publicadaEm }` | `404` (inclui rascunho) |
| SPEC-API-42 | REST Público | `GET /site/{endereco}/paginas/{paginaEndereco}` | — | `200 { endereco, titulo, conteudo, capaImagemUrl }` | `404` (inclui rascunho) |
| SPEC-API-43 | REST Público | `GET /site/{endereco}/modalidades` | — | `200 [{ id, nome, tipo, preco, disponibilidade: DISPONIVEL\|ESGOTADA }]`, só ativas, por `ordem` | `404` |
| SPEC-API-44 | REST Organizador | `GET /eventos/{eventoId}/previa` | — | `200 Site` (`enderecoSite` pode ser `null`) | — |
| SPEC-API-45 | REST Organizador | `GET /eventos/{eventoId}/previa/noticias` | paginação | como API-40 | — |
| SPEC-API-46 | REST Organizador | `GET /eventos/{eventoId}/previa/noticias/{noticiaId}` | — | como API-41 | — |
| SPEC-API-47 | REST Organizador | `GET /eventos/{eventoId}/previa/paginas/{paginaEndereco}` | — | como API-42 | — |
| SPEC-API-48 | REST Organizador | `GET /eventos/{eventoId}/previa/modalidades` | — | como API-43 | — |
| SPEC-API-49 | REST alterado (Público, CSRF) | `POST /eventos/criacao-rapida` | **novos, obrigatórios:** `primeiroNome`, `sobrenome` (2–50, não vazios); inalterados: `nomeEvento`, `email`, `senha`, `tipoEvento` | `201` como hoje; `usuario.primeiroNome` e `usuario.sobrenome` passam a vir preenchidos | `400 ERRO_VALIDACAO` (`detalhes.primeiroNome`, `detalhes.sobrenome`); demais como hoje (`409 EMAIL_JA_CADASTRADO`, `429`) |
| SPEC-API-50 | REST novo (Organizador, CSRF) | `GET` e `PUT /eventos/{id}/site/design`; `GET /site/{endereco}` ganha `design` | `PUT`: `corPrimaria`, `corSecundaria`, `corTexto`, `corFundo`, `bannerImagemId` (nulo remove), `bannerFocoX/Y`, `secoes` (lista de `{ chave, ativa, ordem }` com as quatro chaves `sobre`, `botaoInscricao`, `noticias`, `paginas`; sem repetição de chave ou de ordem; ausente assume as quatro ativas na ordem padrão) | `200` com a configuração, `secoes` em ordem e `bannerUrl` | `400 ERRO_VALIDACAO` (cor, foco, banner, seção ou ordem); `403` sem permissão; `404` sem evento |
| SPEC-API-51 | REST alterado (Organizador, CSRF) | `GET`, `PUT /eventos/{id}/site/design` e `GET /site/{endereco}` ganham `template` | `PUT`: `template?` (ausente assume `MODERNO`) | `200` com `template` na configuração e no site público | `400 ERRO_VALIDACAO` (`template` diferente de `MODERNO`) |
| SPEC-API-52 | REST novo (Organizador, CSRF) | `GET` e `PUT /eventos/{id}/site/conteudo`; `GET /site/{endereco}` ganha `conteudo` | `PUT`: `headline`, `subheadline`, `sobre`, `objetivos`, `contatoEmail`, `contatoTelefone`, `metaDescricao`, `rodape` (todos anuláveis; em branco vira nulo; texto aparado) | `200 ConteudoSite` | `400 ERRO_VALIDACAO` (tamanho, e-mail ou telefone inválido); `403`; `404`; `409 EVENTO_ENCERRADO` |

A prévia mostra só conteúdo `PUBLICADA`, como o site ficará (REF-RN-43). O envio pela prévia não existe (não há `POST`).

### 8.3. Schemas

| Schema | Campos (tipo) |
| :--- | :--- |
| `Convite` | `conviteId` uuid, `email` string, `situacao` `PENDENTE\|ACEITO\|REVOGADO\|EXPIRADO`, `convidadoEm`, `enviadoEm`, `expiraEm` instante, `aceitoEm`, `revogadoEm` instante? |
| `Periodo` | `inicio`, `termino`, `prorrogacao`, `encerramentoEfetivo` instante? |
| `EventoResposta` (novos) | `enderecoSite` string?, `temaSite` `PADRAO`, `papelNoEvento` `PRINCIPAL\|CONVIDADO` (o consumidor trata valor desconhecido como `CONVIDADO`, D30) |
| `NoticiaResumo` | `id`, `titulo`, `situacao` `RASCUNHO\|PUBLICADA`, `capaImagemUrl` string?, `publicadaEm` instante?, `criadoEm`, `atualizadoEm` |
| `Noticia` | `NoticiaResumo` + `conteudo` string (HTML sanitizado), `capaImagemId` uuid? |
| `PaginaResumo` / `Pagina` | como notícia + `endereco` string, `ordem` int |
| `Site` | `enderecoSite`, `temaSite`, `statusEvento` `RASCUNHO\|PUBLICADO\|ENCERRADO`, `nome`, `titulo`, `sigla?`, `tema?`, `tipo`, `formato?`, `dataInicio?`, `dataTermino?`, `localNome?`, `localEndereco?`, `logoUrl?`, `inscricao { situacao, inicio?, termino?, prorrogacao?, encerramentoEfetivo? }`, `paginas [{ endereco, titulo, ordem }]` |
| `inscricao.situacao` | `NAO_CONFIGURADAS` (sem período), `NAO_ABERTAS`, `ABERTAS`, `PRORROGADAS` (aberta e com prorrogação), `ENCERRADAS` (passou o fim ou evento encerrado) |
| `InscricaoCriada` | `situacao` `CONFIRMADA`, `email`, `modalidadeNome`, `tipoModalidade` `GRATUITA\|PAGA`, `valor` decimal?, `cobrado` `false`, `inscritoEm` |
| `InscricaoDetalhe` | `InscricaoCriada` + `primeiroNome`, `sobrenome`, `evento { nome, titulo, enderecoSite, status, dataInicio, dataTermino }` |
| `Inscrito` | `id`, `primeiroNome`, `sobrenome`, `email`, `modalidadeId`, `modalidadeNome`, `inscritoEm` |

Exemplos:

```json
// EventoResposta (API-37)
{ "id": "8a1f0c2e-6b7d-4a53-9f10-2b7c1d4e5f60", "nome": "Jornada de Computação",
  "titulo": "Jornada de Computação", "sigla": "JC", "tema": "Computação e sociedade",
  "tipo": "CONGRESSO", "formato": "ONLINE", "status": "RASCUNHO",
  "dataInicio": "2027-05-15T12:00:00Z", "dataTermino": "2027-05-17T21:00:00Z",
  "localNome": null, "localEndereco": null, "logoUrl": "/api/v1/eventos/8a1f0c2e-6b7d-4a53-9f10-2b7c1d4e5f60/logo",
  "publicadoEm": null, "encerradoEm": null,
  "criadoEm": "2027-01-10T13:00:00Z", "atualizadoEm": "2027-01-10T13:00:00Z",
  "enderecoSite": "jornada-computacao2027", "temaSite": "PADRAO", "papelNoEvento": "PRINCIPAL" }

// POST /eventos/criacao-rapida (API-49) — requisição
{ "primeiroNome": "Ana", "sobrenome": "Souza", "nomeEvento": "Jornada de Computação",
  "email": "ana@exemplo.com", "senha": "********", "tipoEvento": "CONGRESSO" }

// 409 EVENTO_SEM_DATA_INICIO
{ "mensagem": "Informe a data de início do evento antes de salvar o período de inscrição",
  "codigo": "EVENTO_SEM_DATA_INICIO", "detalhes": null }

// 400 PRORROGACAO_NO_PASSADO
{ "mensagem": "A prorrogação precisa ser uma data futura", "codigo": "PRORROGACAO_NO_PASSADO",
  "detalhes": { "prorrogacao": "Deve ser uma data futura" } }

// PUT periodo-inscricao (API-09) — resposta
{ "inicio": "2027-02-01T03:00:00Z", "termino": "2027-04-30T02:59:00Z",
  "prorrogacao": null, "encerramentoEfetivo": "2027-04-30T02:59:00Z" }

// GET equipe (API-01)
{ "itens": [ { "conviteId": "0d6c2a10-1111-4222-8333-944455566677", "email": "ana@exemplo.com",
  "situacao": "PENDENTE", "convidadoEm": "2027-01-10T13:00:00Z", "enviadoEm": "2027-01-10T13:00:00Z",
  "expiraEm": "2027-01-17T13:00:00Z", "aceitoEm": null, "revogadoEm": null } ] }

// GET /site/{endereco} (API-30)
{ "enderecoSite": "jornada-computacao2027", "temaSite": "PADRAO", "statusEvento": "PUBLICADO",
  "nome": "Jornada de Computação", "titulo": "Jornada de Computação", "sigla": "JC",
  "tema": "Computação e sociedade", "tipo": "CONGRESSO", "formato": "ONLINE",
  "dataInicio": "2027-05-15T12:00:00Z", "dataTermino": "2027-05-17T21:00:00Z",
  "localNome": null, "localEndereco": null, "logoUrl": "/api/v1/eventos/8a1f0c2e-6b7d-4a53-9f10-2b7c1d4e5f60/logo",
  "inscricao": { "situacao": "ABERTAS", "inicio": "2027-02-01T03:00:00Z",
    "termino": "2027-04-30T02:59:00Z", "prorrogacao": null, "encerramentoEfetivo": "2027-04-30T02:59:00Z" },
  "paginas": [ { "endereco": "sobre", "titulo": "Sobre", "ordem": 0 } ] }

// POST /site/{endereco}/inscricoes (API-31) — requisição
{ "modalidadeId": "5b0e7a34-2222-4333-8444-955566677788", "primeiroNome": "Ana",
  "sobrenome": "Souza", "email": "ana@exemplo.com", "aceitePrivacidade": true }
// 201
{ "situacao": "CONFIRMADA", "email": "ana@exemplo.com", "modalidadeNome": "Profissional",
  "tipoModalidade": "PAGA", "valor": 150.00, "cobrado": false, "inscritoEm": "2027-02-02T14:00:00Z" }
// 409
{ "mensagem": "Este e-mail já está inscrito. Reenviamos o link para ele.",
  "codigo": "EMAIL_JA_INSCRITO", "detalhes": null }

// POST /inscricoes/consulta (API-32): { "token": "..." } → 200
{ "situacao": "CONFIRMADA", "email": "ana@exemplo.com", "modalidadeNome": "Profissional",
  "tipoModalidade": "PAGA", "valor": 150.00, "cobrado": false, "inscritoEm": "2027-02-02T14:00:00Z",
  "primeiroNome": "Ana", "sobrenome": "Souza",
  "evento": { "nome": "Jornada de Computação", "titulo": "Jornada de Computação",
    "enderecoSite": "jornada-computacao2027", "status": "PUBLICADO",
    "dataInicio": "2027-05-15T12:00:00Z", "dataTermino": "2027-05-17T21:00:00Z" } }

// POST noticias (API-15) — requisição
{ "titulo": "Inscrições abertas", "conteudo": "<p>Participe!</p>", "capaImagemId": null }

// 400 PERIODO_INVALIDO
{ "mensagem": "Período de inscrição inválido", "codigo": "PERIODO_INVALIDO",
  "detalhes": { "prorrogacao": "Não pode passar do início do evento" } }
```

Versionamento e compatibilidade: tudo em `/api/v1`, mudanças aditivas nas respostas. Incompatibilidades de comportamento: a criação rápida exige `primeiroNome` e `sobrenome`; publicação exige endereço e período; `GET /eventos` passa a incluir eventos de terceiros com vínculo; JSON/UUID inválido responde `400` em vez de `500`.

---

## 9. Segurança e privacidade

| ID | Controle | Aplicação | Origem |
| :--- | :--- | :--- | :--- |
| SPEC-SEG-01 | Cookie `auth_token` existente. `permitAll` apenas para: `GET /api/v1/site/**`, `POST /api/v1/site/*/inscricoes`, `POST /api/v1/inscricoes/consulta`, `POST /api/v1/convites/consulta`, `POST /api/v1/convites/ativacao`, `GET /api/v1/imagens/*` | `ConfiguracaoSeguranca` | REF §7 |
| SPEC-SEG-02 | Autorização por evento com `ServicoAcessoEvento` (tabela abaixo). Recursos filhos (modalidade, notícia, página, imagem, convite, inscrição) são sempre buscados com o `evento_id` | Gestão | D1, PRD-RNF-06 |
| SPEC-SEG-03 | CSRF em toda escrita, sem exceções novas | Todos | RNF-SEG-003 |
| SPEC-SEG-04 | Limite de 100/h/IP (SPEC-DEC-12) | API-31 | PRD-RNF-05 |
| SPEC-SEG-05 | Tokens conforme SPEC-DEC-03 e 04; nunca em log, resposta ou caminho de URL; segredo fora do repositório | Convite e inscrição | PRD-RNF-03 |
| SPEC-SEG-06 | Sanitização (SPEC-DEC-09) e escape nos e-mails (SPEC-DEC-08) | Notícias, páginas, e-mails | PRD-RNF-02 |
| SPEC-SEG-07 | Imagens: tipo por magic bytes (sem SVG), nome UUID, `X-Content-Type-Options: nosniff` (padrão do Spring Security) | API-29, 39 | SPEC-EVT-BE-001/SPEC-SEG-06 |
| SPEC-SEG-08 | Neutralização de fórmula no CSV | API-34 | SPEC-DEC-15 |
| SPEC-SEG-09 | Aceite de privacidade obrigatório, com data e versão (`app.privacidade.versao`; valor inicial `provisoria-1`, política em texto provisório, D29); IP não é gravado | API-31 | PRD-RNF-06 |
| SPEC-SEG-10 | Minimização: o link mostra só a própria inscrição; lista e CSV só aos organizadores; API pública não expõe inscritos nem equipe | API-32 a 34 | REF-RN-32, RN-PART-01 |
| SPEC-SEG-11 | Auditoria de equipe (SPEC-DAD-11); logs novos sem e-mail, nome ou token, e o adaptador de e-mail novo não põe e-mail no MDC. Vale só para logs novos: o registro existente (MDC `userEmail` e `emailRecipient`) não é alterado (SPEC-RSK-11) | Equipe, inscrição | REF-RF-08, D30 |
| SPEC-SEG-12 | Aviso de e-mail já inscrito revela a inscrição: risco aceito (PRD-RSK-05), mitigado por SPEC-SEG-04 | API-31 | REF-RN-29 |

Verificações de posse que mudam:

| Ponto no código atual | Hoje | Passa a ser |
| :--- | :--- | :--- |
| `ServicoEvento.listarMeusEventos` | só `organizador_id` | próprios + vínculo `ACEITO` |
| `ServicoEvento.obterMeuEvento`, `atualizarConfiguracaoBasica` | dono | Organizador |
| `ServicoEvento.criarRascunho` | papel `ORGANIZADOR` | inalterado (convidado não ganha o papel) |
| `ServicoModalidade.listar`, `criar`, `atualizar` | dono | Organizador |
| `ServicoLogoEvento.enviarLogo` | dono | Organizador |
| `ServicoLogoEvento.obterLogo` | público | inalterado |
| `ServicoChecklistPublicacao.consultarChecklist` | dono | Organizador (`EMAIL_VERIFICADO` continua sendo o do principal) |
| `ServicoChecklistPublicacao.publicar` | dono | Principal |
| `ServicoEncerramentoEvento.encerrar` | dono | Principal |
| `ServicoAdministracaoRascunhos` | `ADMINISTRADOR` | inalterado; remove também imagens do disco |

Dados pessoais tratados: nome, sobrenome, e-mail, modalidade e aceite do participante (inscrição e contato); e-mail, nome e sobrenome do convidado (acesso); e-mail alvo e ator na auditoria. Retenção e atendimento ao titular não estão definidos (SPEC-QA-09, antes do lançamento). Nome e sobrenome do organizador passam a ser coletados na criação rápida.

---

## 10. Estados e tratamento de erros

| ID | Situação | Comportamento esperado | Resposta ao usuário ou ao sistema |
| :--- | :--- | :--- | :--- |
| SPEC-ERR-01 | Não membro, ou convidado revogado | Nada é lido nem gravado | `404 NAO_ENCONTRADO` |
| SPEC-ERR-02 | Convidado em ação exclusiva | Nada muda | `403 ACESSO_NEGADO` |
| SPEC-ERR-03 | Convite inválido, expirado (inclusive pelo encerramento do evento), revogado ou substituído por reenvio | Nada muda | `400 CONVITE_INVALIDO` "Este convite não é mais válido" |
| SPEC-ERR-04 | Aceite com outra conta | Convite segue `PENDENTE` | `403 CONVITE_OUTRO_EMAIL` |
| SPEC-ERR-05 | Convite duplicado, próprio e-mail, situação incompatível ou já aceito | Nada muda; corrida tratada pela UNIQUE | `409 CONVITE_JA_ATIVO`, `CONVITE_PROPRIO_EMAIL`, `CONVITE_SITUACAO_INVALIDA`, `CONVITE_JA_ACEITO` |
| SPEC-ERR-06 | Ativação com e-mail já cadastrado | Nenhuma conta criada | `409 EMAIL_JA_CADASTRADO` |
| SPEC-ERR-07 | Período inválido ou antecipação | Período inalterado | `400 PERIODO_INVALIDO`; `409 PRORROGACAO_ANTECIPADA` |
| SPEC-ERR-08 | Alteração travada por status (exceto o preenchimento único de SPEC-RN-31) | Nada gravado | `409 EVENTO_PUBLICADO_IMUTAVEL`; `409 EVENTO_ENCERRADO` |
| SPEC-ERR-09 | Endereço reservado ou já publicado; corrida na publicação | Evento segue `RASCUNHO` | `409 ENDERECO_RESERVADO`; `409 ENDERECO_INDISPONIVEL` |
| SPEC-ERR-10 | Endereço de página repetido ou reservado | Nada gravado | `409 ENDERECO_PAGINA_EM_USO`; `409 ENDERECO_PAGINA_RESERVADO` |
| SPEC-ERR-11 | Inscrição fora do período, modalidade indisponível ou esgotada | Nada gravado | `409 INSCRICOES_NAO_ABERTAS`, `INSCRICOES_ENCERRADAS`, `MODALIDADE_INDISPONIVEL`, `MODALIDADE_ESGOTADA` |
| SPEC-ERR-12 | E-mail já inscrito (inclusive em corrida), com período aberto e alguma vaga no evento. Precede a checagem da modalidade escolhida. Com inscrições fechadas ou evento sem vaga, responde o erro correspondente e não reenvia (REF-RN-41) | Não cria; reenvia o mesmo link | `409 EMAIL_JA_INSCRITO` |
| SPEC-ERR-13 | Limite de tentativas | Nada processado | `429 LIMITE_TENTATIVAS_EXCEDIDO` + `Retry-After` |
| SPEC-ERR-14 | Falha de SMTP | Inscrição ou convite mantidos. Na inscrição, `email_enviado_em` fica nulo; no convite, `enviado_em` mantém a data do último envio ou reenvio pedido (REF-RN-47) | Sucesso ao usuário; log `email_inscricao_falhou` ou `email_convite_falhou` |
| SPEC-ERR-15 | Token de inscrição desconhecido | — | `404 NAO_ENCONTRADO` |
| SPEC-ERR-16 | Imagem inválida ou grande | Arquivo descartado | `400 IMAGEM_TIPO_INVALIDO`; `413 IMAGEM_TAMANHO_EXCEDIDO` |
| SPEC-ERR-17 | Site de rascunho ou endereço inexistente; conteúdo não publicado | — | `404 NAO_ENCONTRADO` |
| SPEC-ERR-18 | Salvar período em evento sem data de início | Período inalterado | `409 EVENTO_SEM_DATA_INICIO` |
| SPEC-ERR-19 | Prorrogação que não é futura | Período inalterado | `400 PRORROGACAO_NO_PASSADO` |

---

## 11. Estratégia de verificação

| ID | Requisito coberto | Tipo de verificação | Evidência esperada |
| :--- | :--- | :--- | :--- |
| SPEC-TST-01 | SPEC-RF-01 a 03, 05, 06; RN-04 a 09; DEC-03, 14; ERR-03 a 06 | Integração | Convidar, ativar, aceitar, reenviar, expirar (`Clock` e encerramento manual e automático), revogar, reconvidar; token antigo inválido; 4 ações na auditoria; só hash no banco |
| SPEC-TST-02 | SPEC-RF-04; RN-01 a 03; SEG-02; ERR-01, 02 | Integração de autorização | Matriz principal × convidado × revogado × estranho × admin em todas as rotas de gestão; revogado recebe `404` na requisição seguinte com o mesmo cookie |
| SPEC-TST-03 | SPEC-RF-07, 25; RN-10 a 13, 31 a 33; RNF-01; ERR-07, 18, 19 | Unitário e integração | Fronteiras (`=` início do evento), mudança de data no rascunho reprova checklist, prorrogação só para depois e só futura, período sem data de início recusado, publicado sem período preenche uma única vez |
| SPEC-TST-04 | SPEC-RF-08; RN-18; ERR-08 | Integração | Publicado: criar, aumentar, desativar, reativar; nome, preço, tipo, ordem e redução recusados; `vagasOcupadas` preservado após `PUT` |
| SPEC-TST-05 | SPEC-RF-09, 10, 25; RN-15 a 17, 31; DEC-07, 16; ERR-09 | Integração | Reservados (inclusive `assets`), caixa alta, sugestão; dois rascunhos iguais publicados em paralelo: um `200`, outro `409` e segue rascunho; publicado sem endereço grava uma única vez e o site entra no ar |
| SPEC-TST-06 | SPEC-RF-11, 15; RN-21, 22; ERR-17 | Integração | Rascunho `404`; publicado e encerrado `200`; prévia só para organizadores; cinco situações de inscrição |
| SPEC-TST-07 | SPEC-RF-12 a 14; RN-19, 20, 34; RNF-02, 07; SEG-06, 07; ERR-10, 16 | Unitário e integração | Corpus XSS; `img` externa removida; `.exe` como `.png` recusado; 10,1 MB `413` com código de imagem; notícia publicada em evento encerrado; `PUT` sem capa mantém a capa; limite de 100.000 medido após sanitizar; formato do endereço de página; republicar mantém `publicadaEm` |
| SPEC-TST-08 | SPEC-RF-16, 17; RN-14, 23, 25, 26; RNF-04, 06; SEG-09; ERR-11 | Integração (PostgreSQL) | Teste concorrente de SPEC-RNF-04; inscrição concorrente com encerramento e desativação; aceite `false` recusado; paga com `cobrado=false` |
| SPEC-TST-09 | SPEC-RF-18; RN-24, 29; RNF-05; SEG-04, 12; ERR-12, 13 | Integração | Repetição (outra caixa) reenvia o mesmo link; corrida do mesmo e-mail na última vaga; 101ª tentativa `429`, contando reenvios e recusas, sem contar JSON ou UUID malformado; sem reenvio com inscrições fechadas ou evento sem vaga |
| SPEC-TST-10 | SPEC-RF-19, 20; RN-27, 28; DEC-04, 08; RNF-03; SEG-05; ERR-14, 15 | Integração com `PortaNotificacaoEmail` simulada | E-mail só após commit; falha não desfaz; link consulta só a própria inscrição; nome com HTML escapado; nenhum token em log |
| SPEC-TST-11 | SPEC-RF-21, 22; SEG-08, 10; RNF-01 | Integração | Paginação; CSV com BOM, datas em São Paulo, `=1+1` neutralizado; não membro `404` |
| SPEC-TST-12 | SPEC-RF-23; DAD-01 a 11 | Integração de migração e boot | `V2` aplica em PostgreSQL (Testcontainers) e a aplicação sobe no perfil `local` (H2); excluir rascunho remove filhos e arquivos e mantém auditoria |
| SPEC-TST-13 | SPEC-SEG-01, 03, 11; RNF-08; DEC-15 | Integração e revisão | Escrita pública sem CSRF `403`; CORS expõe `Content-Disposition`; JSON/UUID inválido `400`; revisão de contratos e logs |
| SPEC-TST-14 | SPEC-DEC-06 (e 16) | Integração concorrente (PostgreSQL) | Escrita atrasada no evento não reverte `ENCERRADO`; duas gravações únicas simultâneas em publicado: só uma vence; aceite de convite concorrente com encerramento não deixa vínculo aceito após encerrar |
| SPEC-TST-15 | SPEC-RF-24; RN-30; API-49 | Integração | `201` grava nome e sobrenome e os devolve em `usuario`; ausente, vazio ou fora de 2–50: `400` com o campo em `detalhes`, sem conta nem evento; publicação sem item novo de nome |
| SPEC-TST-16 | SPEC-RF-26; RN-35; API-50 | Unitário e integração | Cor fora de `#RRGGBB` e foco fora de 0–100 rejeitados; banner de outro evento ou acima de 5 MB: `400`; `design` gravado aparece no site público; padrão sem banner |
| SPEC-TST-17 | SPEC-RF-27; RN-36; API-51 | Unitário e integração | `template` ausente assume `MODERNO` e é normalizado para maiúsculas; diferente de `MODERNO`: `400 ERRO_VALIDACAO`; padrão de evento novo e site público devolvem `MODERNO` |

Os testes existentes de publicação (`EventoControladorIT`, `ChecklistPublicacaoTest`, `ServicoChecklistPublicacaoTest`) precisam informar endereço e período, e `CriacaoRapidaControladorIT`, nome e sobrenome. Os `*IT` exigem Docker.

---

## 12. Observabilidade e telemetria

| Métrica do PRD | Evento ou indicador técnico | Onde é emitido (back / front) | Retenção |
| :--- | :--- | :--- | :--- |
| PRD-MET-01 | Logs `noticia_publicada`, `pagina_publicada` (`eventoId`); no banco, `situacao = PUBLICADA` | back | conforme política do ambiente |
| PRD-MET-02 | Log `inscricao_confirmada` (`eventoId`, `modalidadeId`) após commit; tabela `inscricoes` | back | log: política do ambiente; banco: SPEC-QA-09 |
| PRD-MET-03 | Logs `email_inscricao_enviado`, `email_inscricao_falhou`; `email_enviado_em` (aceito pelo SMTP, não entrega) | back | idem |
| — | Logs `convite_enviado`, `email_convite_falhou`, `convite_aceito`, `convite_revogado`; `WARN` de limite excedido | back | idem |

---

## 13. Impacto nos projetos e dependências

| Projeto | Impacto | Dependência externa | Observação |
| :--- | :--- | :--- | :--- |
| back-econference | `modulo-evento` (maior parte), portas em `modulo-utilitario`, adaptadores e modelos de e-mail em `modulo-autenticacao`, `V2`, configuração, `README.md`, `docs-agents/`, Postman | SMTP; OWASP HTML Sanitizer | Dependência, contratos, CORS e módulo autorizados (SPEC-QA-18). Variáveis: `INSCRICAO_TOKEN_SEGREDO`, `SITE_IMAGENS_DIRETORIO` |
| front-econference | Rotas `/{endereco}` (com `noticias`, `inscricao` e páginas), `/convite`, `/inscricao`, `/privacidade`; equipe, site, período, inscritos; `papelNoEvento`; novos itens de checklist; nome e sobrenome na criação rápida | Editor de texto | SPEC própria, consumindo a seção 8 |
| Infraestrutura | Domínio `econference.com.br`, proxy, origem CORS, `app.email.base-url`, disco persistente | — | SPEC-QA-19 |

---

## 14. Migração, rollout e reversão

- **Ordem de publicação:** (1) definir variáveis e diretório de imagens; (2) back com `V2` e front juntos, pois o checklist novo impede publicar, e a criação rápida sem nome passa a ser recusada, pelo front antigo.
- **Compatibilidade durante a transição:** rotas e campos existentes permanecem; a restrição é a publicação.
- **Estratégia de rollout:** corte por release, sem feature flag. O lançamento pode usar o texto provisório da política (PRD-DEP-03 não bloqueia; SPEC-RSK-10). Antes dele: métricas e evidências (PRD-QA-01) e tratamento de SPEC-QA-09 e 19.
- **Plano de reversão:** voltar back e front. A `V2` é aditiva (colunas novas anuláveis ou com padrão) e pode permanecer; o Flyway ignora por padrão migração futura já aplicada. Convidados perdem o acesso e site/inscrições ficam indisponíveis; os dados são preservados. Não apagar tabelas com inscrições.

---

## 15. Riscos e premissas técnicas

| ID | Risco ou premissa | Probabilidade | Impacto | Mitigação | Dono |
| :--- | :--- | :--- | :--- | :--- | :--- |
| SPEC-RSK-01 | Proxy sem configuração faz todos os usuários dividirem o limite de 100/h; cabeçalho confiado sem critério permite burlar | alta | alto | SPEC-DEC-12; validar na implantação | [a definir] |
| SPEC-RSK-02 | Robôs ocupam vagas sem volta (PRD-RSK-02) | média | alto | Limite por IP; aumentar vagas | [a definir] |
| SPEC-RSK-03 | Formulário e convite usados para enviar e-mail indesejado (IPs distintos, contas descartáveis; convite sem limite) | média | alto | Escape, limite de inscrição; sem limite por destinatário nem de convites, por decisão (D28) | [a definir] |
| SPEC-RSK-04 | Conta pré-criada por terceiro com o e-mail convidado | baixa | médio | Aceite exige token e conta do e-mail; o convidado recupera a senha, o que invalida sessões (`ServicoSenha`) | [a definir] |
| SPEC-RSK-05 | E-mails com maiúsculas: `/registrar` e `/entrar` comparam com caixa (`RepositorioUsuarioJpa`) | média | médio | Novos fluxos comparam sem caixa e gravam minúsculas; correção do legado fora desta SPEC | [a definir] |
| SPEC-RSK-06 | Disco local e contadores em memória não suportam várias instâncias | média | médio | Uma instância no MVP | [a definir] |
| SPEC-RSK-07 | Envio assíncrono perdido em reinício | média | médio | Reenvio (SPEC-DEC-08) | [a definir] |
| SPEC-RSK-08 | `application.yml` traz credenciais padrão em texto claro | alta | alto | Trocar e exigir variáveis de ambiente (pré-existente) | [a definir] |
| SPEC-RSK-09 | Conteúdo fraudulento em site público sem moderação (PRD-RSK-04) | média | alto | Sanitização; `rel=nofollow` | [a definir] |
| SPEC-RSK-10 | Política de privacidade provisória no lançamento descumpre a LGPD (PRD-RSK-08) | média | alto | **Risco aceito pelo usuário** (D29); substituir pelo texto definitivo e atualizar `app.privacidade.versao` | Produto |
| SPEC-RSK-11 | Registro existente grava e-mail no MDC (`userEmail`, `emailRecipient`), e ele acompanha também linhas de log novas em requisições autenticadas | alta | médio | Fora desta entrega: logging existente não é alterado (D30 aplicada só aos logs novos) | [a definir] |

---

## 16. Questões em aberto

| ID | Questão | Dono | Prazo | Bloqueia aprovação? |
| :--- | :--- | :--- | :--- | :--- |
| SPEC-QA-01 | Resolvida: PRD-EVT-002 e esta SPEC aprovados com condições em 2026-12-28; métricas e evidências (PRD-QA-01) antes do lançamento | Usuário (masco54) | Antes do lançamento | não |
| SPEC-QA-02 | Resolvida: a política usa texto e versão provisórios, sem bloquear desenvolvimento nem lançamento (D29, SPEC-RSK-10). O texto definitivo segue em PRD-QA-02 | Produto | — | não |
| SPEC-QA-03 | Resolvida: quem foi revogado pode ser convidado de novo (D22) | Produto | — | não |
| SPEC-QA-04 | Resolvida: o conteúdo do convidado permanece (D22) | Produto | — | não |
| SPEC-QA-05 | Resolvida: convite `EXPIRADO` pode ser reenviado, com evento não encerrado (D22) | Produto | — | não |
| SPEC-QA-06 | Resolvida: não; convite pendente expira no encerramento, inclusive automático (D21) | Produto | — | não |
| SPEC-QA-07 | Resolvida: não há reenvio com inscrições fechadas ou evento sem vaga (REF-RN-41) | Produto | — | não |
| SPEC-QA-08 | Resolvida: conta reenvios e recusas, não requisições mal formadas (REF-RN-48); sem limite por destinatário (D28) | Produto | — | não |
| SPEC-QA-09 | Prazo de retenção de inscrições e auditoria, e atendimento a correção/exclusão do titular (LGPD) | [a definir] | Antes do lançamento | não |
| SPEC-QA-10 | Resolvida: republicar mantém a data da primeira publicação (REF-RN-42) | Produto | — | não |
| SPEC-QA-11 | Resolvida: a prévia mostra só conteúdo publicado (REF-RN-43) | Produto | — | não |
| SPEC-QA-12 | Resolvida: só `DISPONIVEL`/`ESGOTADA` (REF-RN-44) | Produto | — | não |
| SPEC-QA-13 | Resolvida: evento já publicado preenche endereço e período uma única vez (D23, SPEC-DEC-16) | Produto | — | não |
| SPEC-QA-14 | Resolvida: `assets` entra na lista de reservados | Produto | — | não |
| SPEC-QA-15 | Resolvida: só tela e checklist, sem e-mail (REF-RN-45) | Produto | — | não |
| SPEC-QA-16 | Resolvida: nome e sobrenome obrigatórios na criação rápida (D20, SPEC-RF-24); o checklist não muda (sem `NOME_ORGANIZADOR`, como no código) | Produto | — | não |
| SPEC-QA-17 | Resolvida: não há limite de convites (D28) | Produto | — | não |
| SPEC-QA-18 | Resolvida: autorizadas as alterações no `modulo-evento`, os contratos REST e o CORS desta SPEC, o OWASP Java HTML Sanitizer e `.harness\`; `RULES.md` §1 passa a incluir o `modulo-evento` | Usuário (masco54) | — | não |
| SPEC-QA-19 | Topologia de produção: proxy, domínio da API (mesmo site do front, por `SameSite=Lax`), CORS (padrão atual `https://app.econference.com`, diferente de `econference.com.br`) | [a definir] | Antes do lançamento | não |
| SPEC-QA-20 | Resolvida: prorrogação que não é futura é recusada (REF-RN-53, `PRORROGACAO_NO_PASSADO`) | Produto | — | não |

---

## 17. Matriz de rastreabilidade

| PRD (épico ou jornada) | SPEC (requisitos e contratos) | Verificação | Slice planejado |
| :--- | :--- | :--- | :--- |
| PRD-EPI-01 | SPEC-RF-01 a 06, SPEC-API-01 a 07, 36 a 38, SPEC-DEC-02, 03, 14 | SPEC-TST-01, 02 | a preencher na Fase 3 |
| PRD-EPI-02 | SPEC-RF-07, 08, SPEC-API-08 a 10, 38, SPEC-DEC-06 | SPEC-TST-03, 04 | a preencher na Fase 3 |
| PRD-EPI-03 | SPEC-RF-09 a 11, SPEC-API-11 a 13, 30, 35, 37, SPEC-DEC-07, 11 | SPEC-TST-05, 06 | a preencher na Fase 3 |
| PRD-EPI-04 | SPEC-RF-12 a 15, SPEC-API-14 a 29, 39 a 48, SPEC-DEC-09, 10 | SPEC-TST-06, 07 | a preencher na Fase 3 |
| PRD-EPI-05 | SPEC-RF-16 a 18, SPEC-API-31, 43, SPEC-DEC-05, 12 | SPEC-TST-08, 09 | a preencher na Fase 3 |
| PRD-EPI-06 | SPEC-RF-19, 20, SPEC-API-32, SPEC-DEC-04, 08 | SPEC-TST-10 | a preencher na Fase 3 |
| PRD-EPI-07 | SPEC-RF-21, 22, SPEC-API-33, 34 | SPEC-TST-11 | a preencher na Fase 3 |
| PRD-JRN-01 | SPEC-RF-01 a 04, SPEC-API-02, 05 a 07, 36 | SPEC-TST-01, 02 | a preencher na Fase 3 |
| PRD-JRN-02 | SPEC-RF-05, SPEC-API-01, 04, SPEC-RN-03 | SPEC-TST-01, 02 | a preencher na Fase 3 |
| PRD-JRN-03 | SPEC-RF-07, 08, SPEC-API-08 a 10 | SPEC-TST-03, 04 | a preencher na Fase 3 |
| PRD-JRN-04 | SPEC-RF-09 a 15, SPEC-API-11 a 30, 35 | SPEC-TST-05 a 07 | a preencher na Fase 3 |
| PRD-JRN-05 | SPEC-RF-16 a 19, SPEC-API-31, 43 | SPEC-TST-08 a 10 | a preencher na Fase 3 |
| PRD-JRN-06 | SPEC-RF-20, SPEC-API-32 | SPEC-TST-10 | a preencher na Fase 3 |
| PRD-JRN-07 | SPEC-RF-21, 22, SPEC-API-33, 34 | SPEC-TST-11 | a preencher na Fase 3 |
| PRD-RNF-01 | SPEC-RNF-01 | SPEC-TST-03, 11 | a preencher na Fase 3 |
| PRD-RNF-02 | SPEC-RNF-02, SPEC-SEG-06 | SPEC-TST-07 | a preencher na Fase 3 |
| PRD-RNF-03 | SPEC-RNF-03, SPEC-SEG-05 | SPEC-TST-01, 10 | a preencher na Fase 3 |
| PRD-RNF-04 | SPEC-RNF-04, SPEC-DEC-05 | SPEC-TST-08 | a preencher na Fase 3 |
| PRD-RNF-05 | SPEC-RNF-05, SPEC-SEG-04 | SPEC-TST-09 | a preencher na Fase 3 |
| PRD-RNF-06 | SPEC-RNF-06, SPEC-SEG-09, 10 | SPEC-TST-08, 11 | a preencher na Fase 3 |
| PRD-RNF-09 | SPEC-RNF-07, SPEC-API-15, 22 | SPEC-TST-07 | a preencher na Fase 3 |
| PRD-RNF-10 | SPEC-RNF-08 | SPEC-TST-13 | a preencher na Fase 3 |
| PRD-ESC-17 | SPEC-RF-24, SPEC-RN-30, SPEC-API-49 | SPEC-TST-15 | S37 |
| PRD-ESC-18 | SPEC-RF-25, SPEC-RN-31, SPEC-API-09, 11, SPEC-DEC-16 | SPEC-TST-03, 05, 14 | S12, S15 |
| PRD-ESC-19 | SPEC-RN-06, 32 a 34, SPEC-API-05 a 07, 09, 10, 17 | SPEC-TST-01, 03, 07 | S09 a S13, S20, S22 |

Os slices estão no [plano](./implementation-slices.md), seção 3. PRD-RNF-07 e 08 não se aplicam ao back-end (SPEC de front).

---

## 18. Gate de aprovação técnica (Fase 2 → Fase 3)

A numeração de fases segue o [fluxo AI-PDLC](<../../specs-econference/00 - ai-pdlc-fluxo-operacional.md>).

- [x] Todo `PRD-EPI-` e `PRD-JRN-` em escopo tem ao menos um `SPEC-RF-` ou `SPEC-API-` correspondente
- [x] Todo `PRD-RNF-` aplicável tem um `SPEC-RNF-` com critério mensurável
- [x] Decisões de arquitetura registradas com alternativas e consequências
- [x] Modelo de dados, contratos e erros definidos para os requisitos em escopo
- [ ] Controles de segurança e privacidade definidos para dados pessoais (faltam retenção e direitos do titular, SPEC-QA-09; a política é provisória, SPEC-RSK-10)
- [x] Estratégia de verificação cobre todos os requisitos
- [x] Migração, rollout e reversão descritos
- [x] Nenhuma questão com "Bloqueia aprovação? = sim" em aberto
- [x] Aprovadores técnicos registraram a decisão

**Decisão:** aprovada com condições — 2026-12-28 — usuário (masco54). Condições, antes do lançamento: métricas e evidências preenchidas (PRD-QA-01). Seguem abertas, sem bloquear a implementação e a tratar antes do lançamento: SPEC-QA-09 e SPEC-QA-19. Política de privacidade provisória: risco de LGPD aceito (SPEC-RSK-10).

**Autorizações registradas** (SPEC-QA-18): alteração do `modulo-evento`, contratos REST e CORS desta SPEC, OWASP Java HTML Sanitizer e `.harness\`.

---

## 19. Histórico de revisões

| Versão | Data | Autor | Alteração |
| :--- | :--- | :--- | :--- |
| v0.1 | 2026-12-28 | Copilot (assistente) | Rascunho inicial a partir de PRD-EVT-002 v0.1, do refinamento e da análise do código de `back-econference` |
| v0.2 | 2026-12-28 | Copilot (assistente) com o usuário | Aprovada com condições. Decisões D20 a D30 e REF-RN-41 a 55; QAs resolvidas, exceto 09 e 19. Novos: SPEC-RF-24, 25, RN-30 a 34, DEC-16, API-49, ERR-18, 19, TST-14, 15, RSK-10, 11. Contratos alterados: API-02, 03, 05, 09 a 12, 15, 17, 19, 22, 24, 31, 35 |
