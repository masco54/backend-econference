# Arquitetura

Monólito modular Maven. Cada módulo tem sua árvore de pacotes sob `com.econference`.

## Módulos

| Módulo | Artifact | Dependências internas |
|--------|----------|----------------------|
| `modulo-utilitario` | `econference-modulo-utilitario` | nenhuma |
| `modulo-autenticacao` | `econference-modulo-autenticacao` | `modulo-utilitario` |
| `modulo-evento` | `econference-modulo-evento` | `modulo-utilitario` |
| `modulo-aplicacao` | `econference-modulo-aplicacao` | `modulo-utilitario`, `modulo-autenticacao`, `modulo-evento` |

Confirme em `modulo-*/pom.xml` antes de adicionar dependências.

## Pacotes principais (verificados)

- `com.econference.utilitario.*`: `configuracao` (ex.: `ConfiguracaoCors`), `contrato`, entidade base e exceções.
- `com.econference.autenticacao.*`:
  - `adaptador.entrada.web`: controladores REST.
  - `adaptador.saida.persistencia`: repositórios JPA (ex.: `RepositorioTokenRedefinicaoSenhaJpa`).
  - `adaptador.saida.email`: envio de e-mail.
  - `aplicacao.servico`: serviços e casos de uso (ex.: `ServicoSenha`, `ServicoAutenticacao`).
  - `configuracao`: segurança, JWT e bootstrap (ex.: `ConfiguracaoSeguranca`, `ExecutorBootstrapAdmin`).
  - `dominio`: entidades (ex.: `TokenRedefinicaoSenha`).
- `com.econference.aplicacao`: classe principal em `modulo-aplicacao`.

## Regras de dependência

- Ports & Adapters: aplicação e domínio não dependem de web nem de persistência.
- Contratos entre módulos ficam em `modulo-utilitario`. A implementação fica no módulo que a fornece e precisa de bean (`@Component`/`@Service`).
- Bean ausente quebra o boot (`UnsatisfiedDependencyException`). Confirme a implementação antes de expor nova porta.

## Varredura do Spring

A classe `@SpringBootApplication` está em `modulo-aplicacao`. Os pacotes precisam estar sob `com.econference` para serem descobertos. Confirme antes de mudar pacotes.
