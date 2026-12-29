# S37 - Nome e sobrenome na criação rápida

## Status
Concluído. C3 `mvn -B verify` BUILD SUCCESS (162 testes, 0 falhas; log `c3-S37.log`); C4 ok (package exit 0; `/api/v1/autenticacao/saude` 200; `POST /api/v1/eventos/criacao-rapida` sem CSRF 403).

## Arquivos (alterados)
- `modulo-utilitario/.../contrato/PortaCriacaoContaOrganizador.java`: `criarContaOrganizador(primeiroNome, sobrenome, email, senha)`.
- `modulo-autenticacao/.../AdaptadorCriacaoContaOrganizador.java`: grava nome e sobrenome na conta.
- `modulo-evento/.../dto/requisicao/RequisicaoCriacaoRapida.java`: `primeiroNome` e `sobrenome` com `@NotBlank @Size(min=2, max=50)`, iguais a `RequisicaoRegistro`.
- `modulo-evento/.../CasoUsoCriacaoRapida.java`, `ServicoCriacaoRapida.java`, `ControladorCriacaoRapida.java`: propagam os campos novos.
- `modulo-aplicacao/src/test/.../CriacaoRapidaControladorIT.java`: helper `corpo` envia nome e sobrenome; 2 testes novos (gravação e devolução em `usuario`; ausente ou fora de 2–50 retorna 400 com campo em `detalhes`, sem conta nem evento).
- `docs/postman/econference.postman_collection.json`: requisição "Criação rápida de evento" adicionada (a coleção não tinha o endpoint). JSON validado.

## Source IDs
- SPEC-RF-24 (`docs-specs/site-inscricao-evento-spec.md:72`), SPEC-RN-30 (:110), SPEC-API-49 (:371), SPEC-TST-15 (:545).
- Validação de referência: `RequisicaoRegistro.java` (`@NotBlank @Size(min = 2, max = 50)`).

## Não validado / pendências
- "Contas antigas sem nome não são alteradas": garantido por não haver migração de dados; não há teste dedicado.
- Checklist sem `NOME_ORGANIZADOR`: não alterado; sem teste dedicado.
- A coleção Postman usa a variável `{{xsrfToken}}`, que precisa existir no ambiente. Ela não está em `econference-local.postman_environment.json`; o preenchimento é manual, descrito na requisição.
- A coleção Postman está defasada em outras rotas (ex.: `/api/v1/auth/register`); fora do escopo deste slice e não foi alterada.

## Próximo passo
S36 (fechamento e regressão), depende de S01 a S35 e S37.
