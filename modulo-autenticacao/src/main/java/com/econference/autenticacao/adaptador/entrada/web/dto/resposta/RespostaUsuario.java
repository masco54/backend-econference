package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;
import java.util.UUID;

public record RespostaUsuario(
        UUID id,
        String primeiroNome,
        String sobrenome,
        String email,
        String telefone,
        boolean emailVerificado,
        Set<String> papeis
) {
}
