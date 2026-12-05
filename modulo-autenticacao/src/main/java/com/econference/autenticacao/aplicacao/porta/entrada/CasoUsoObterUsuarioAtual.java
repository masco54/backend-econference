package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.Usuario;

import java.util.UUID;

public interface CasoUsoObterUsuarioAtual {

    Usuario getUser(UUID userId);
}
