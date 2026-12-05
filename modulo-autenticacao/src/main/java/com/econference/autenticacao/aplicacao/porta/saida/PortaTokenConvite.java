package com.econference.autenticacao.aplicacao.porta.saida;

public interface PortaTokenConvite {

    boolean validateReviewerToken(String token);

    boolean validateCoOrganizerToken(String token);
}
