package com.econference.evento.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SanitizadorConteudoSiteTest {

    private static final String IMAGEM_UUID = "/api/v1/imagens/3f2a1b4c-5d6e-4f70-8a9b-0c1d2e3f4a5b";

    private final SanitizadorConteudoSite sanitizador = new SanitizadorConteudoSite();

    @Test
    void removeCorpusDeXssDoRequisitoRnf02() {
        String html = "<script>alert(1)</script><p onclick=\"x()\">oi</p>"
                + "<a href=\"javascript:alert(1)\">l</a><iframe src=\"https://x\"></iframe>"
                + "<svg onload=\"alert(1)\"></svg><p style=\"color:red\">s</p>";

        String saida = sanitizador.sanitizar(html, valor -> false);

        assertThat(saida).doesNotContain("<script", "onclick", "javascript:", "<iframe", "<svg", "style=", "onload");
        assertThat(saida).contains("<p>oi</p>");
    }

    @Test
    void mantemTagsPermitidasEAdicionaRelNoLink() {
        String saida = sanitizador.sanitizar(
                "<h2>T</h2><ul><li><strong>a</strong></li></ul><a href=\"https://exemplo.org\">x</a>",
                valor -> false);

        assertThat(saida).contains("<h2>T</h2>", "<ul><li><strong>a</strong></li></ul>");
        assertThat(saida).contains("href=\"https://exemplo.org\"", "rel=\"noopener noreferrer nofollow\"");
    }

    @Test
    void removeImagemExternaEDeOutroEvento() {
        String externa = sanitizador.sanitizar("<img src=\"https://tracker.exemplo/p.png\" alt=\"a\">", valor -> true);
        String outroEvento = sanitizador.sanitizar("<img src=\"" + IMAGEM_UUID + "\" alt=\"a\">", valor -> false);

        assertThat(externa).doesNotContain("<img");
        assertThat(outroEvento).doesNotContain("<img");
    }

    @Test
    void mantemImagemDoProprioEvento() {
        String saida = sanitizador.sanitizar("<img src=\"" + IMAGEM_UUID + "\" alt=\"capa\">", IMAGEM_UUID::equals);

        assertThat(saida).contains("src=\"" + IMAGEM_UUID + "\"", "alt=\"capa\"");
    }

    @Test
    void entradaNulaVirouVazio() {
        assertThat(sanitizador.sanitizar(null, valor -> false)).isEmpty();
    }
}
