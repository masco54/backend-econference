package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

/** Textos e contato exibidos no site do evento (SPEC-DAD-12). Campos em branco são guardados como nulos. */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConteudoSite {

    private static final int LIMITE_TEXTO_LONGO = 5000;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEFONE = Pattern.compile("^\\+?[0-9 ()\\-]{8,30}$");

    @Column(name = "conteudo_headline", length = 200)
    private String headline;

    @Column(name = "conteudo_subheadline", length = 300)
    private String subheadline;

    @Column(name = "conteudo_sobre", length = LIMITE_TEXTO_LONGO)
    private String sobre;

    @Column(name = "conteudo_objetivos", length = LIMITE_TEXTO_LONGO)
    private String objetivos;

    @Column(name = "conteudo_contato_email", length = 254)
    private String contatoEmail;

    @Column(name = "conteudo_contato_telefone", length = 30)
    private String contatoTelefone;

    @Column(name = "conteudo_meta_descricao", length = 300)
    private String metaDescricao;

    @Column(name = "conteudo_rodape", length = 500)
    private String rodape;

    /** Conteúdo ainda não preenchido; usado para eventos anteriores à coluna existir. */
    public static ConteudoSite vazio() {
        return new ConteudoSite();
    }

    /** Valida e monta o conteúdo informado pelo organizador. */
    public static ConteudoSite de(String headline, String subheadline, String sobre, String objetivos,
                                  String contatoEmail, String contatoTelefone, String metaDescricao,
                                  String rodape) {
        ConteudoSite conteudo = new ConteudoSite();
        conteudo.headline = texto(headline, 200, "O título do site");
        conteudo.subheadline = texto(subheadline, 300, "O subtítulo do site");
        conteudo.sobre = texto(sobre, LIMITE_TEXTO_LONGO, "O texto sobre o evento");
        conteudo.objetivos = texto(objetivos, LIMITE_TEXTO_LONGO, "Os objetivos do evento");
        conteudo.contatoEmail = email(contatoEmail);
        conteudo.contatoTelefone = telefone(contatoTelefone);
        conteudo.metaDescricao = texto(metaDescricao, 300, "A descrição para buscadores");
        conteudo.rodape = texto(rodape, 500, "O rodapé do site");
        return conteudo;
    }

    private static String texto(String valor, int limite, String nome) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpo = valor.trim();
        if (limpo.length() > limite) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    nome + " deve ter no máximo " + limite + " caracteres", null);
        }
        return limpo;
    }

    private static String email(String valor) {
        String limpo = texto(valor, 254, "O e-mail de contato");
        if (limpo != null && !EMAIL.matcher(limpo).matches()) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "O e-mail de contato é inválido", null);
        }
        return limpo;
    }

    private static String telefone(String valor) {
        String limpo = texto(valor, 30, "O telefone de contato");
        if (limpo != null && !TELEFONE.matcher(limpo).matches()) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "O telefone de contato é inválido", null);
        }
        return limpo;
    }
}
