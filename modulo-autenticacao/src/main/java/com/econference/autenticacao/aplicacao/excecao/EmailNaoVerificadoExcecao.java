package com.econference.autenticacao.aplicacao.excecao;

public class EmailNaoVerificadoExcecao extends RuntimeException {

    public EmailNaoVerificadoExcecao() {
        super("Email não verificado");
    }
}
