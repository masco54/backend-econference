package com.econference.utilitario.excecao;

import lombok.Getter;

@Getter
public class ArquivoInvalidoExcecao extends RuntimeException {

    private final String codigo;

    public ArquivoInvalidoExcecao(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }
}
