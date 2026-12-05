# Convenções

## Idioma e nomes

- Código em pt-BR: pacotes, classes, métodos, variáveis, tabelas e colunas.
- Pacotes em minúsculas, sem acento e sem `ç`.
- Classes e interfaces em `PascalCase`. Métodos e variáveis em `camelCase`.
- Exemplos reais: `Usuario`, `SessaoUsuario`, `TokenVerificacaoEmail`, `TokenRedefinicaoSenha`, `PapelUsuario`, `EntidadeBase`.
- Logs, mensagens de validação e respostas de erro em pt-BR.

## Contratos externos (não alterar sem aviso)

- Endpoints em `/api/v1/autenticacao/...` e `/api/v1/usuarios/...` (ver lista no README).
- Campos de DTO e JSON já expostos ficam como estão. Confirme com o frontend antes de traduzir.
- Cookie `auth_token` (JWT, HttpOnly).

## Código

- Lombok para getters, setters e builders.
- Comente apenas trechos que precisem de esclarecimento.

## Commits

- O histórico usa prefixos como `feat:`, `fix:` e `refactor:` (ex.: `ea32dee refactor: remove unused configuration files...`). Siga o padrão.
