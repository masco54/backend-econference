# S02 — Erros de entrada padronizados (400)

## Arquivos alterados
- `modulo-utilitario/.../excecao/ErroRequisicaoExcecao.java` (novo): exceção 400 com `codigo`, `detalhes`.
- `modulo-utilitario/.../excecao/AcessoNegadoExcecao.java`: aceita `codigo` opcional (default `ACESSO_NEGADO`).
- `modulo-utilitario/.../excecao/ManipuladorExcecoesGlobal.java`: handlers para `ErroRequisicaoExcecao`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` → 400 `ERRO_VALIDACAO`; handler 403 usa `ex.getCodigo()`.
- `modulo-aplicacao/src/test/.../ErrosEntradaIT.java` (novo, 2 testes: JSON malformado em `/api/v1/autenticacao/entrar`; UUID inválido em `GET /api/v1/eventos/{eventoId}`).

## Validações
- C1 `mvn -B -q clean test-compile`: exit 0.
- C3 `mvn -B verify`: BUILD SUCCESS, 71 ITs, 0 falhas (`ErrosEntradaIT` 2/2).
- C4 (mudança de runtime): `package` ok; jar com `--spring.profiles.active=local` subiu; `GET /api/v1/autenticacao/saude` → 200 `{"status":"up","module":"autenticacao"}`; processo parado por PID.

## Não alterado
- Nenhuma dependência, contrato, CORS ou cookie novo. Nenhuma edição de migração.

## Próximo passo
- S03 (`ServicoAcessoEvento`, entidade e repositório de convite, leitura de `convites_organizador`).
