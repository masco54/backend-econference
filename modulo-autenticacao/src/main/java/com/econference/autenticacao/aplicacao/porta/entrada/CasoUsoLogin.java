package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.Usuario;

public interface CasoUsoLogin {

    ResultadoLogin login(String email, String password);

    record ResultadoLogin(Usuario user, String rawJwt) {
    }
}
