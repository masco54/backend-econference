package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.Usuario;

public interface CasoUsoLogin {

    ResultadoLogin entrar(String email, String senha);

    record ResultadoLogin(Usuario usuario, String jwtBruto) {
    }
}
