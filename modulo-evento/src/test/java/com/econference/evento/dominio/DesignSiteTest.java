package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DesignSiteTest {

    @Test
    void aceitaCoresHexadecimaisENormalizaParaMaiusculas() {
        DesignSite design = de("#ff0000", "#00Ff00", "#111111", "#FAFAFA", 0, 100);

        assertThat(design.getCorPrimaria()).isEqualTo("#FF0000");
        assertThat(design.getCorSecundaria()).isEqualTo("#00FF00");
        assertThat(design.getBannerFocoX()).isZero();
        assertThat(design.getBannerFocoY()).isEqualTo(100);
    }

    @Test
    void recusaCorSemSerHexadecimalDeSeisDigitos() {
        assertThatThrownBy(() -> de("azul", "#00FF00", "#111111", "#FAFAFA", 50, 50))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de("#FFF", "#00FF00", "#111111", "#FAFAFA", 50, 50))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de(null, "#00FF00", "#111111", "#FAFAFA", 50, 50))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void recusaFocoForaDeZeroACem() {
        assertThatThrownBy(() -> de("#FF0000", "#00FF00", "#111111", "#FAFAFA", 101, 50))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de("#FF0000", "#00FF00", "#111111", "#FAFAFA", 50, null))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void assumeTemplateModernoQuandoAusente() {
        DesignSite design = DesignSite.de("#FF0000", "#00FF00", "#111111", "#FAFAFA",
                UUID.randomUUID(), 50, 50, DesignSite.SECOES_PADRAO, null);

        assertThat(design.getTemplate()).isEqualTo("MODERNO");
    }

    @Test
    void normalizaTemplateParaMaiusculas() {
        DesignSite design = DesignSite.de("#FF0000", "#00FF00", "#111111", "#FAFAFA",
                UUID.randomUUID(), 50, 50, DesignSite.SECOES_PADRAO, "moderno");

        assertThat(design.getTemplate()).isEqualTo("MODERNO");
    }

    @Test
    void recusaTemplateDiferenteDeModerno() {
        assertThatThrownBy(() -> DesignSite.de("#FF0000", "#00FF00", "#111111", "#FAFAFA",
                UUID.randomUUID(), 50, 50, DesignSite.SECOES_PADRAO, "CLASSICO"))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void listaSecoesNaOrdemInformadaPeloOrganizador() {
        DesignSite design = de(List.of(
                new DesignSite.Secao("paginas", true, 0),
                new DesignSite.Secao("sobre", false, 3),
                new DesignSite.Secao("noticias", true, 1),
                new DesignSite.Secao("botaoInscricao", true, 2)));

        assertThat(design.listarSecoes()).extracting(DesignSite.Secao::chave)
                .containsExactly("paginas", "noticias", "botaoInscricao", "sobre");
        assertThat(design.listarSecoes().get(3).ativa()).isFalse();
    }

    @Test
    void recusaSecaoFaltandoChaveRepetidaOuDesconhecida() {
        assertThatThrownBy(() -> de(List.of(
                new DesignSite.Secao("sobre", true, 0),
                new DesignSite.Secao("botaoInscricao", true, 1),
                new DesignSite.Secao("noticias", true, 2))))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de(List.of(
                new DesignSite.Secao("sobre", true, 0),
                new DesignSite.Secao("sobre", true, 1),
                new DesignSite.Secao("noticias", true, 2),
                new DesignSite.Secao("paginas", true, 3))))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de(List.of(
                new DesignSite.Secao("sobre", true, 0),
                new DesignSite.Secao("botaoInscricao", true, 1),
                new DesignSite.Secao("noticias", true, 2),
                new DesignSite.Secao("video", true, 3))))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void recusaOrdemRepetidaOuNegativa() {
        assertThatThrownBy(() -> de(List.of(
                new DesignSite.Secao("sobre", true, 0),
                new DesignSite.Secao("botaoInscricao", true, 0),
                new DesignSite.Secao("noticias", true, 2),
                new DesignSite.Secao("paginas", true, 3))))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de(List.of(
                new DesignSite.Secao("sobre", true, -1),
                new DesignSite.Secao("botaoInscricao", true, 1),
                new DesignSite.Secao("noticias", true, 2),
                new DesignSite.Secao("paginas", true, 3))))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    private static DesignSite de(String primaria, String secundaria, String texto, String fundo,
                                 Integer focoX, Integer focoY) {
        return DesignSite.de(primaria, secundaria, texto, fundo, UUID.randomUUID(), focoX, focoY,
                DesignSite.SECOES_PADRAO, null);
    }

    private static DesignSite de(List<DesignSite.Secao> secoes) {
        return DesignSite.de("#FF0000", "#00FF00", "#111111", "#FAFAFA", UUID.randomUUID(), 50, 50, secoes, null);
    }
}
