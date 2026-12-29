package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnderecoSiteTest {

    private static Evento rascunho() {
        return Evento.novoRascunho(UUID.randomUUID(), "Congresso", TipoEvento.CONGRESSO, FormatoEvento.PRESENCIAL);
    }

    @Test
    void normalizar_removeEspacosEMinusculas() {
        assertThat(EnderecoSite.normalizar("  Meu-Evento  ")).isEqualTo("meu-evento");
        assertThat(EnderecoSite.normalizar(null)).isNull();
    }

    @Test
    void formato_aceitaSomenteRegraDaRn15() {
        assertThat(EnderecoSite.formatoValido("abc")).isTrue();
        assertThat(EnderecoSite.formatoValido("ab")).isFalse();
        assertThat(EnderecoSite.formatoValido("a".repeat(61))).isFalse();
        assertThat(EnderecoSite.formatoValido("-abc")).isFalse();
        assertThat(EnderecoSite.formatoValido("abc-")).isFalse();
        assertThat(EnderecoSite.formatoValido("ab--cd")).isFalse();
        assertThat(EnderecoSite.formatoValido("ab_cd")).isFalse();
    }

    @Test
    void reservados_incluemAssets() {
        assertThat(EnderecoSite.reservado("assets")).isTrue();
        assertThat(EnderecoSite.reservado("event-request")).isTrue();
        assertThat(EnderecoSite.reservado("evento-2026")).isFalse();
    }

    @Test
    void definirEndereco_rascunhoLimpaComNull() {
        Evento evento = rascunho();
        evento.definirEndereco("congresso-2026");
        evento.definirEndereco(null);

        assertThat(evento.getEnderecoSite()).isNull();
    }

    @Test
    void definirEndereco_formatoInvalidoEhErroDeValidacao() {
        assertThatThrownBy(() -> rascunho().definirEndereco("A B"))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void definirEndereco_reservadoEhConflito() {
        assertThatThrownBy(() -> rascunho().definirEndereco("Assets"))
                .isInstanceOf(ConflitoNegocioExcecao.class)
                .hasFieldOrPropertyWithValue("codigo", "ENDERECO_RESERVADO");
    }

    @Test
    void definirEndereco_publicadoSemEnderecoAceitaUmaVez() {
        Evento evento = rascunho();
        evento.setStatus(StatusEvento.PUBLICADO);

        evento.definirEndereco("congresso-2026");
        assertThat(evento.getEnderecoSite()).isEqualTo("congresso-2026");

        assertThatThrownBy(() -> evento.definirEndereco("outro-endereco"))
                .isInstanceOf(ConflitoNegocioExcecao.class)
                .hasFieldOrPropertyWithValue("codigo", "EVENTO_PUBLICADO_IMUTAVEL");
    }

    @Test
    void sugestaoBase_semAcentosHifenizadaECompletaCurta() {
        assertThat(EnderecoSite.sugerirBase("Ação Social 2026!")).isEqualTo("acao-social-2026");
        assertThat(EnderecoSite.sugerirBase("Ab")).isEqualTo("ab-evento");
        assertThat(EnderecoSite.sugerirBase("!!!")).isEqualTo("evento");
        assertThat(EnderecoSite.sugerirBase("a".repeat(80))).hasSize(60);
    }

    @Test
    void sugestaoSufixo_respeitaLimiteDeSessentaCaracteres() {
        assertThat(EnderecoSite.comSufixo("api", 2)).isEqualTo("api-2");
        String sufixado = EnderecoSite.comSufixo("a".repeat(60), 3);
        assertThat(sufixado).hasSize(60).endsWith("-3");
        assertThat(EnderecoSite.formatoValido(sufixado)).isTrue();
    }

    @Test
    void definirEndereco_publicadoNaoAceitaNull() {
        Evento evento = rascunho();
        evento.setStatus(StatusEvento.PUBLICADO);

        assertThatThrownBy(() -> evento.definirEndereco(null))
                .isInstanceOf(ConflitoNegocioExcecao.class)
                .hasFieldOrPropertyWithValue("codigo", "EVENTO_PUBLICADO_IMUTAVEL");
    }
}
