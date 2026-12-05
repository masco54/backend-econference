package com.econference.autenticacao.aplicacao.excecao;

public class EmailJaExisteExcecao extends RuntimeException {

    public EmailJaExisteExcecao(String email) {
        super("Email já cadastrado: " + email);
    }
}
