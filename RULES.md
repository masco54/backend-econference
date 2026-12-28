# RULES.md

Contrato operacional para agentes de IA (Devin, GitHub Copilot, Claude Code, Codex e similares). Este arquivo define governança, segurança e limites de atuação. Não depende de nenhuma ferramenta específica.

## 1. Propósito e Escopo

- Projeto: backend **eConference**, monólito modular Maven com Spring Boot 3.4.4 e Java 24.
- Escopo atual: `modulo-autenticacao`, `modulo-evento` e suas dependências (`modulo-utilitario`, `modulo-aplicacao`). Módulos fora desse escopo não devem ser alterados sem aprovação.
- Convenções técnicas (nomes, comandos, estrutura) ficam em `AGENTS.md` e `docs-agents/`. Este arquivo não as repete.

## 2. Precedência e Conflitos

1. **`RULES.md`** (este arquivo): governança, segurança e limites. Prevalece sobre os demais.
2. **`AGENTS.md`**: roteador operacional, fluxo e comandos verificados.
3. **`docs-agents/*.md`**: detalhes técnicos, carregados sob demanda.
4. **`README.md`**: documentação de uso, pode estar desatualizada.
5. **Instruções da tarefa**: valem dentro dos limites acima. Se conflitarem com este arquivo, pare e pergunte.

Se `RULES.md` não existir ou estiver incompleto, não invente regras: registre a lacuna e peça orientação.

## 3. Progressive Disclosure

### Context Pack mínimo

Antes de agir, carregue apenas:
- este arquivo;
- `AGENTS.md`;
- o documento de `docs-agents/` indicado pela tabela de roteamento do `AGENTS.md` para a tarefa atual;
- os arquivos diretamente envolvidos na mudança.

### Roteamento sob demanda

- Consulte a tabela "Documentos sob demanda" do `AGENTS.md` e carregue **somente** os documentos da tarefa atual.
- Nunca carregue todos os documentos de `docs-agents/` de uma vez.
- Ao trocar de tarefa ou de módulo, prefira uma janela de contexto nova com um Context Pack novo.

## 4. Trabalho por Slice

Cada mudança deve ser uma fatia vertical pequena e verificável.

- **Escopo:** descreva em uma frase o que a fatia altera e o módulo onde ela vive.
- **Limites:** não misture refatoração de nomes, mudança de contrato e mudança de schema na mesma fatia.
- **Source IDs:** cite os arquivos e linhas usados como evidência (`caminho:linha`) na descrição da entrega.

## 5. Human In The Loop (HITL)

### 5.1 Pode fazer sem aprovação

- Ler código, configurações e documentação do repositório.
- Compilar (`mvn -B -DskipTests package`, `mvn -B -q clean test-compile`).
- Renomear identificadores dentro do escopo da fatia, mantendo o build verde.
- Corrigir documentação técnica em `docs-agents/` e `AGENTS.md` quando a evidência estiver no código.
- Subir a aplicação localmente para validar o health check.

### 5.2 Deve pedir aprovação

- Excluir arquivos, pacotes ou módulos (ex.: resquícios de testes ou pastas vazias).
- Alterar contratos REST (paths, campos JSON) ou o comportamento de cookies e CORS.
- Alterar o schema de banco em migrations já aplicadas em ambiente real.
- Adicionar ou remover dependências Maven.
- Alterar o escopo de módulos fora de `modulo-autenticacao` e `modulo-evento`.
- Criar `RULES.md` ou qualquer regra de governança nova.

### 5.3 Nunca pode fazer

- Commitar ou expor segredos, senhas, tokens ou chaves reais.
- Reproduzir em respostas, logs ou arquivos novos valores de segredo já presentes em `application.yml`.
- Executar comandos destrutivos sobre o banco de produção ou sobre dados reais.
- Reescrever o histórico do git (force push, rebase de commits publicados) sem autorização explícita.
- Desabilitar testes, validações de segurança ou o Flyway para fazer o build passar.

## 6. Arquitetura e Invariantes

- Ports & Adapters: a camada de aplicação e o domínio não dependem de web nem de persistência (`docs-agents/arquitetura.md`).
- Contratos entre módulos ficam em `modulo-utilitario`. A implementação deve existir como bean no módulo que a fornece.
- O pacote raiz `com.econference` precisa cobrir todos os módulos, senão o Spring não os descobre.
- Bean ausente quebra o boot com `UnsatisfiedDependencyException`. Confirme a implementação antes de expor nova porta.
- Nomes de pacotes, classes, tabelas e colunas são em pt-BR (`docs-agents/convenções.md`). Mantenha o padrão ao criar código novo.
- A migration `V1` é o baseline consolidado. Em ambiente real, não edite migration aplicada; crie nova versão (`docs-agents/database.md`).
- Ao renomear métodos de repositório Spring Data derivados (ex.: `findBy...`), atualize o nome ou adicione `@Query` com os nomes de atributo Java.

## 7. Segurança

- Autenticação por JWT em cookie. Mudanças em JWT, senha, cookies ou CORS exigem aprovação (§5.2) e validação com o frontend (`docs-agents/seguranca.md`).
- Hash de senha com BCrypt. Não troque o algoritmo sem aprovação.
- Credenciais padrão em `application.yml` (senha de administrador, segredo JWT, senha SMTP) devem ser substituídas por variáveis de ambiente. Não as copie para outros arquivos.
- Valide entradas de API com Bean Validation e não exponha detalhes internos em respostas de erro.

## 8. Testes, Comandos e Evidências

Comandos verificados (detalhes em `AGENTS.md`):

```powershell
mvn -B -DskipTests package
mvn -B test
mvn -B -q clean test-compile
java -jar modulo-aplicacao\target\econference-modulo-aplicacao-0.0.1-SNAPSHOT.jar
curl http://localhost:8080/api/v1/autenticacao/saude
```

- Use `clean` após renomear pacotes, classes ou migrations: o Flyway lê `target/classes` antigo e falha com versões duplicadas.
- Testes unitários (Surefire, `*Test.java`): `mvn -B test`. Não exigem Docker.
- Testes de integração (`*IT`) rodam via Failsafe (configurado em `modulo-aplicacao/pom.xml`) com `mvn -B verify` e exigem Docker ativo. Sem Docker, não afirme que passaram (`docs-agents/testes.md`).
- Lint e formatação não estão configurados. Não afirme que o código passou em lint.
- **Evidências obrigatórias na entrega:** arquivos alterados, comandos executados e resultado, o que não foi validado.

## 9. Harness Engineering

- Antes de implementar, defina a verificação: qual comando ou teste prova que a fatia funciona.
- Prefira mudanças pequenas e reversíveis, validadas uma de cada vez.
- Sempre que possível, valide o boot da aplicação e o health check depois de mudanças de runtime.
- Se uma verificação falhar, investigue a causa antes de tentar outra abordagem.

## 10. Política de Modelos

- Use o modelo disponível na ferramenta para tarefas de leitura e análise.
- Para mudanças amplas (muitos arquivos ou refatorações transversais), divida em fatias e valide cada uma.
- Não delegue a um subagente tarefas que exijam edição coordenada de muitos arquivos sem um checkpoint de build. Subagentes que reverteram trabalho parcial já ocorreram neste repositório.

## 11. Smart Zone e Dumb Zone

- **Smart Zone:** contexto curto e focado (uma fatia, um módulo, um documento de `docs-agents/`). Decisões são confiáveis aqui.
- **Dumb Zone:** contexto longo, misturando módulos, históricos e documentos. Nessa zona, reduza o escopo, reabra uma janela nova com o Context Pack mínimo e releia os arquivos antes de editar.

## 12. Definition of Done

Uma fatia só está concluída quando:

- [ ] O escopo cabe em `modulo-autenticacao` (ou em outro módulo aprovado).
- [ ] `mvn -B -q clean test-compile` passa sem erros.
- [ ] Para mudanças de runtime, a aplicação sobe e `GET /api/v1/autenticacao/saude` responde 200.
- [ ] Nenhuma regra de §5.3 foi violada e nenhum segredo foi exposto.
- [ ] Documentação afetada em `AGENTS.md` ou `docs-agents/` foi atualizada.
- [ ] A entrega lista arquivos alterados, comandos executados e o que não foi validado.
