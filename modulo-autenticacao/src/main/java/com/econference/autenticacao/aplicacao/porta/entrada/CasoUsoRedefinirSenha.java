package com.econference.autenticacao.aplicacao.porta.entrada;

public interface CasoUsoRedefinirSenha {

    void resetPassword(String token, String newPassword);
}
