package com.econference.utilitario.excecao;

public class LimiteTentativasExcedidoExcecao extends RuntimeException {

    private final long segundosParaNovaTentativa;

    public LimiteTentativasExcedidoExcecao(long segundosParaNovaTentativa) {
        super("Muitas tentativas. Tente novamente mais tarde");
        this.segundosParaNovaTentativa = segundosParaNovaTentativa;
    }

    public long getSegundosParaNovaTentativa() {
        return segundosParaNovaTentativa;
    }
}
