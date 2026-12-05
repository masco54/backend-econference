package com.econference.utilitario.excecao;

public record RespostaErro(String message, String code, Object details) {

    public RespostaErro(String message, String code) {
        this(message, code, null);
    }
}
