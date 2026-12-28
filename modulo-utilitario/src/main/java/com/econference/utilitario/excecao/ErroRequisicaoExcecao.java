package com.econference.utilitario.excecao;

public class ErroRequisicaoExcecao extends RuntimeException {

    private final String codigo;
    private final transient Object detalhes;

    public ErroRequisicaoExcecao(String codigo, String message, Object detalhes) {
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
