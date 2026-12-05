package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.Usuario;

import java.util.UUID;

public interface CasoUsoAtualizarPerfil {

    Usuario updateProfile(UUID authenticatedUserId, UUID targetUserId, String firstName, String lastName, String phone);
}
