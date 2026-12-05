package com.econference.autenticacao.aplicacao.porta.entrada;

public interface CasoUsoAlterarSenha {

    void changePassword(java.util.UUID userId, String currentPassword, String newPassword);
}
