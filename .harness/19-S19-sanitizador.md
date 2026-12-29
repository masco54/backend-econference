# S19 — Sanitizador

## Status
Concluído (C1, C2, C3 e C4 validados).

## Arquivos alterados
- modulo-evento/pom.xml: dependência `com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer:20261228.1` (versão fixa, só no módulo evento; SPEC-DEC-09 / SPEC-QA-18).
- modulo-evento/.../aplicacao/servico/SanitizadorConteudoSite.java (novo, `@Component`): `sanitizar(String html, Predicate<String> imagemDoEvento)`. Permitidos: h2, h3, h4, p, br, strong, b, em, i, ul, ol, li, a[href] (http, https, mailto) com `rel="noopener noreferrer nofollow"`, img[src, alt] com src `/api/v1/imagens/{uuid}` aceito pelo predicado. Nulo vira vazio.
- modulo-evento/src/test/.../aplicacao/servico/SanitizadorConteudoSiteTest.java (novo, 5 casos: corpus RNF-02, tags e rel, img externa/outro evento removida, img do próprio evento mantida, nulo).

## Comandos e resultados
- C1 `mvn -B -q clean test-compile`: EXIT=0.
- C2 `mvn -B test`: BUILD SUCCESS, 45 testes do módulo evento.
- C3 `mvn -B verify "-DargLine=-Xmx1024m -Xss512k"`: BUILD SUCCESS, 120 ITs, 0 falhas.
- C4: jar com perfil local, health 200, PID 4588 parado.

## Source IDs
- SPEC-DEC-09 (site-inscricao-evento-spec.md:203), SPEC-RNF-02 (:125), SPEC-SEG-06 (:474), SPEC-TST-07 (:537). PRD-RNF-02 (prd-site-inscricao-evento.md:152).

## Decisões e pendências
- A política é montada a cada chamada, pois o predicado de imagem varia por evento. Simples, mas pode ser cacheada em S20 se houver custo medido.
- Limite de 100.000 caracteres fica para S20 (medido após sanitizar).
- A checagem de que a imagem pertence ao evento é responsabilidade do chamador (S20).

## Próximo passo
S20 (ver docs-specs\implementation-slices.md:416).
