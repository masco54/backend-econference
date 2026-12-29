package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import org.junit.jupiter.api.Test;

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

    private static DesignSite de(String primaria, String secundaria, String texto, String fundo,
                                 Integer focoX, Integer focoY) {
        return DesignSite.de(primaria, secundaria, texto, fundo, UUID.randomUUID(), focoX, focoY,
                true, true, true, true);
    }
}
