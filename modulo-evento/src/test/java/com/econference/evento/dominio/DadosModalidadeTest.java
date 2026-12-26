package com.econference.evento.dominio;

import com.econference.utilitario.excecao.NegocioExcecao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DadosModalidadeTest {

    @Test
    void precoPagoSomadoComCentavosResultaEmTrintaCentavos() {
        BigDecimal soma = new BigDecimal("0.10").add(new BigDecimal("0.20"));

        DadosModalidade dados = new DadosModalidade("Estudante", TipoModalidade.PAGA, soma, 10, 1, true);

        assertThat(dados.preco()).isEqualByComparingTo("0.30");
        assertThat(dados.preco().scale()).isEqualTo(2);
    }

    @Test
    void modalidadeGratuitaNaoAceitaPreco() {
        assertThatThrownBy(() -> new DadosModalidade("Ouvinte", TipoModalidade.GRATUITA, BigDecimal.TEN, 10, 1, true))
                .isInstanceOf(NegocioExcecao.class);
    }

    @Test
    void modalidadePagaExigePrecoPositivoComNoMaximoDuasCasas() {
        assertThatThrownBy(() -> new DadosModalidade("Paga", TipoModalidade.PAGA, BigDecimal.ZERO, 10, 1, true))
                .isInstanceOf(NegocioExcecao.class);
        assertThatThrownBy(() -> new DadosModalidade("Paga", TipoModalidade.PAGA, new BigDecimal("0.001"), 10, 1, true))
                .isInstanceOf(NegocioExcecao.class);
    }
}
