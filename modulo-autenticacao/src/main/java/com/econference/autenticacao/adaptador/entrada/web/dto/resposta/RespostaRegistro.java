package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.UUID;

public record RespostaRegistro(
        UUID userId,
        boolean reviewerLinked,
        boolean coOrganizerLinked
) {
}
