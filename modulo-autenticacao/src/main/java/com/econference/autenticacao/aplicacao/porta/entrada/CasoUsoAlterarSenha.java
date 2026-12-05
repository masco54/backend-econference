package com.econference.autenticacao.aplicacao.porta.entrada;

public interface CasoUsoAlterarSenha {

    void alterarSenha(java.util.UUID usuarioId, String senhaAtual, String novaSenha);
}
