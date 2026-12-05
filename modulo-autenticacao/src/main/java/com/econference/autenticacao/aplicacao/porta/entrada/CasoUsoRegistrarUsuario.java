package com.econference.autenticacao.aplicacao.porta.entrada;

import java.util.UUID;

public interface CasoUsoRegistrarUsuario {

    ResultadoRegistro register(String firstName, String lastName, String email, String password,
                               String phone, String invitationToken, String coOrganizerToken);

    record ResultadoRegistro(UUID userId, boolean reviewerLinked, boolean coOrganizerLinked) {
    }
}
