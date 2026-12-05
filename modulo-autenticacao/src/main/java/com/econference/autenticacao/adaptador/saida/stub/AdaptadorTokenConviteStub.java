package com.econference.autenticacao.adaptador.saida.stub;

import com.econference.autenticacao.aplicacao.porta.saida.PortaTokenConvite;
import org.springframework.stereotype.Component;

@Component
public class AdaptadorTokenConviteStub implements PortaTokenConvite {

    @Override
    public boolean validateReviewerToken(String token) {
        return false;
    }

    @Override
    public boolean validateCoOrganizerToken(String token) {
        return false;
    }
}
