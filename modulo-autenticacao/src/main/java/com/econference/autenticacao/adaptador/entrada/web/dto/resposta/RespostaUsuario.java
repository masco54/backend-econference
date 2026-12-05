package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;
import java.util.UUID;

public record RespostaUsuario(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        boolean emailVerified,
        Set<String> roles
) {
}
