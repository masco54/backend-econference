# S14 — Modalidades após publicar

## Escopo
- Em PUBLICADO, a modalidade pode ser ativada e desativada (ativa muda nos dois sentidos). Nome, tipo, preço e ordem continuam imutáveis; quantidade só aumenta (409 `EVENTO_PUBLICADO_IMUTAVEL` caso contrário).
- `vagasOcupadas` (coluna `vagas_ocupadas` da V2, gerida pelo banco) passa a ser lida e exposta em `ModalidadeResposta`, somente leitura.

## Arquivos
- `modulo-evento/dominio/ModalidadeInscricao.java`: mapeia `vagasOcupadas` (insertable/updatable false); `atualizar` deixa de exigir `ativa` igual em publicado; fábrica `nova` e método `aplicar`.
- `modulo-evento/.../dto/resposta/ModalidadeResposta.java`: campo `vagasOcupadas`.
- `modulo-evento/.../dto/mapeador/MapeadorModalidade.java`: preenche `vagasOcupadas`.
- Testes: `modulo-evento/src/test/.../dominio/ModalidadeInscricaoTest.java` (4 unitários, novo); `modulo-aplicacao/src/test/.../EventoControladorIT.java` (+1 IT: alternar ativa em publicado e `vagasOcupadas=0`).
- Sem migração nova, sem dependência, sem contrato novo.

## Validação
- C1 OK. C2 BUILD SUCCESS (26 testes do módulo evento).
- C3: primeira execução com 1 falha, causada por meu teste (usava quantidade 1 com modalidade criada com 50, o que é redução e devolve 409 corretamente). Corrigido o teste. Reexecução: BUILD SUCCESS, 108 testes (log `14-S14-c3.log`).
- C4: package OK; jar com profile local; `/api/v1/autenticacao/saude` = 200 na porta 8080; processo parado por PID.

## Source IDs
- SPEC-API-38, SPEC-ERR-08, SPEC-RN-18, SPEC-DAD-03, SPEC-DEC-05, SPEC-TST-04 (`docs-specs\site-inscricao-evento-spec.md`).

## Próximo passo
S15 (endereço do site; depende de S02, S04, S05) conforme `docs-specs\implementation-slices.md`.
