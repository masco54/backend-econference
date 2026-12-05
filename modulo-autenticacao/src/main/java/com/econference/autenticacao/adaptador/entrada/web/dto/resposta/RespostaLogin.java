package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;
import java.util.UUID;

public record RespostaLogin(
        UUID id,
        String firstName,
        String lastName,
        String email,
        Set<String> roles
) {
}
