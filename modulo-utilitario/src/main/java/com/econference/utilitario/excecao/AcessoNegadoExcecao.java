package com.econference.utilitario.excecao;

public class AcessoNegadoExcecao extends RuntimeException {

    private static final String CODIGO_PADRAO = "ACESSO_NEGADO";

    private final String codigo;

    public AcessoNegadoExcecao(String message) {
        this(CODIGO_PADRAO, message);
    }

    public AcessoNegadoExcecao(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
