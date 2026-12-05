package com.econference.autenticacao.aplicacao.porta.entrada;

public interface CasoUsoRedefinirSenha {

    void redefinirSenha(String token, String novaSenha);
}
