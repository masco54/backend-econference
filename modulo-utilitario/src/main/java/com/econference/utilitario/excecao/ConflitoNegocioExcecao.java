package com.econference.utilitario.excecao;

public class ConflitoNegocioExcecao extends RuntimeException {

    private final String codigo;
    private final transient Object detalhes;

    public ConflitoNegocioExcecao(String codigo, String message) {
        this(codigo, message, null);
    }

    public ConflitoNegocioExcecao(String codigo, String message, Object detalhes) {
        super(message);
        this.codigo = codigo;
        this.detalhes = detalhes;
    }

    public String getCodigo() {
        return codigo;
    }

    public Object getDetalhes() {
        return detalhes;
    }
}
