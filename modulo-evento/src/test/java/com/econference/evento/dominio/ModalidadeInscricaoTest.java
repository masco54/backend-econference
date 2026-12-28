package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModalidadeInscricaoTest {

    private static DadosModalidade dados(int quantidade, int ordem, boolean ativa) {
        return new DadosModalidade("Ouvinte", TipoModalidade.GRATUITA, null, quantidade, ordem, ativa);
    }

    private static ModalidadeInscricao modalidade() {
        return ModalidadeInscricao.nova(UUID.randomUUID(), dados(10, 1, true));
    }

    @Test
    void publicado_permiteAtivarEDesativar() {
        ModalidadeInscricao modalidade = modalidade();

        modalidade.atualizar(dados(10, 1, false), true);
        assertThat(modalidade.isAtiva()).isFalse();

        modalidade.atualizar(dados(10, 1, true), true);
        assertThat(modalidade.isAtiva()).isTrue();
    }

    @Test
    void publicado_permiteAumentarQuantidadeMasNaoReduzir() {
        ModalidadeInscricao modalidade = modalidade();

        modalidade.atualizar(dados(20, 1, true), true);
        assertThat(modalidade.getQuantidade()).isEqualTo(20);

        assertThatThrownBy(() -> modalidade.atualizar(dados(5, 1, true), true))
                .isInstanceOf(ConflitoNegocioExcecao.class);
    }

    @Test
    void publicado_recusaAlterarOrdem() {
        ModalidadeInscricao modalidade = modalidade();

        assertThatThrownBy(() -> modalidade.atualizar(dados(10, 2, true), true))
                .isInstanceOf(ConflitoNegocioExcecao.class);
    }

    @Test
    void rascunho_permiteQualquerAlteracao() {
        ModalidadeInscricao modalidade = modalidade();

        modalidade.atualizar(dados(3, 2, false), false);

        assertThat(modalidade.getQuantidade()).isEqualTo(3);
        assertThat(modalidade.getOrdem()).isEqualTo(2);
        assertThat(modalidade.isAtiva()).isFalse();
    }
}
