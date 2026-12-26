package com.econference.utilitario.excecao;

public record RespostaErro(String mensagem, String codigo, Object detalhes) {

    public RespostaErro(String mensagem, String codigo) {
        this(mensagem, codigo, null);
    }
}
