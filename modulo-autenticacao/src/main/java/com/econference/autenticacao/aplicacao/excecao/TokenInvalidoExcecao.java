package com.econference.autenticacao.aplicacao.excecao;

public class TokenInvalidoExcecao extends RuntimeException {

    public TokenInvalidoExcecao(String message) {
        super(message);
    }
}
