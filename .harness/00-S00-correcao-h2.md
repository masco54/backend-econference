# S00 - Correção aprovada do console H2

## Aprovação
- Usuário masco54 aprovou a correção dos matchers do console H2 em `ConfiguracaoSeguranca.java` (linhas ~55 e ~73 do baseline), condicionando-os à propriedade `spring.h2.console.enabled`.

## Alteração
- Arquivo: `modulo-autenticacao\src\main\java\com\econference\autenticacao\configuracao\ConfiguracaoSeguranca.java`
- Campo `h2ConsoleHabilitado` lido de `${spring.h2.console.enabled:false}`.
- `ignoringRequestMatchers(PathRequest.toH2Console())` (csrf) e `requestMatchers(PathRequest.toH2Console()).permitAll()` só são aplicados quando o console está habilitado.
- Sem nova dependência, contrato, CORS ou cookie.

## Efeito em produção
- Perfis sem `spring.h2.console.enabled=true` (padrão, postgres, test): o matcher H2 não é registrado; `/h2-console/**` cai em `anyRequest().authenticated()`.
- Perfil local (`application-local.yml` com console habilitado): comportamento inalterado.

## Resultados
- C1 `mvn -B -q clean test-compile`: executado como parte do ciclo de verify (ver abaixo).
- C3 `mvn -B verify`: BUILD SUCCESS, exit code 0. Log: `.harness\00-verify-rerun.log` (não versionado, `*.log` ignorado).
  - utilitario: 3 testes OK; autenticacao: 3 OK; evento: 10 OK; aplicacao: 65 ITs OK, 0 falhas.
- C2 e C4 não foram reexecutados separadamente nesta rodada.

## Estado
- S00 concluído com esta correção.
- S01 a S37 e S36: não iniciados nesta execução (ver relatório final).
