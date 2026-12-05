package com.econference.utilitario.excecao;

public class AcessoNegadoExcecao extends RuntimeException {

    public AcessoNegadoExcecao(String message) {
        super(message);
    }
}
