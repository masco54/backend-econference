package com.econference.autenticacao.aplicacao.porta.saida;

public interface PortaEnvioEmail {

    void sendVerificationEmail(String to, String firstName, String token);

    void sendPasswordResetEmail(String to, String firstName, String token);
}
