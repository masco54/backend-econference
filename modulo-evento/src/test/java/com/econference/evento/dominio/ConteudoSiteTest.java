package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConteudoSiteTest {

    @Test
    void textoEmBrancoViraNuloEAparadoNasBordas() {
        ConteudoSite conteudo = de("  Encontro  ", "   ", null, null, null, null, null, null);

        assertThat(conteudo.getHeadline()).isEqualTo("Encontro");
        assertThat(conteudo.getSubheadline()).isNull();
    }

    @Test
    void recusaTituloAcimaDoLimite() {
        String titulo = "x".repeat(201);

        assertThatThrownBy(() -> de(titulo, null, null, null, null, null, null, null))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void recusaEmailETelefoneComFormatoInvalido() {
        assertThatThrownBy(() -> de(null, null, null, null, "nao-e-email", null, null, null))
                .isInstanceOf(ErroRequisicaoExcecao.class);
        assertThatThrownBy(() -> de(null, null, null, null, null, "abc", null, null))
                .isInstanceOf(ErroRequisicaoExcecao.class);
    }

    @Test
    void aceitaEmailETelefoneValidos() {
        ConteudoSite conteudo = de(null, null, null, null, "contato@exemplo.com", "+55 (11) 99999-0000",
                null, null);

        assertThat(conteudo.getContatoEmail()).isEqualTo("contato@exemplo.com");
        assertThat(conteudo.getContatoTelefone()).isEqualTo("+55 (11) 99999-0000");
    }

    private static ConteudoSite de(String headline, String subheadline, String sobre, String objetivos,
                                   String email, String telefone, String metaDescricao, String rodape) {
        return ConteudoSite.de(headline, subheadline, sobre, objetivos, email, telefone, metaDescricao, rodape);
    }
}
