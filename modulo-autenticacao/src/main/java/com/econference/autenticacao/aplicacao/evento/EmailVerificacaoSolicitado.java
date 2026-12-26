package com.econference.autenticacao.aplicacao.evento;

public record EmailVerificacaoSolicitado(String email, String token) {
}
