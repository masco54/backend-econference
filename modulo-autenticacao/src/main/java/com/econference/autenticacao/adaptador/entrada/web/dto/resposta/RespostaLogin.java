package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;
import java.util.UUID;

public record RespostaLogin(
        UUID id,
        String primeiroNome,
        String sobrenome,
        String email,
        Set<String> papeis
) {
}
