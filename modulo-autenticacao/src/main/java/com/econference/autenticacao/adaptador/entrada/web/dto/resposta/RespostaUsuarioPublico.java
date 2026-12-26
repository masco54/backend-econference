package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;
import java.util.UUID;

public record RespostaUsuarioPublico(
        UUID id,
        String primeiroNome,
        String sobrenome,
        Set<String> papeis
) {
}
