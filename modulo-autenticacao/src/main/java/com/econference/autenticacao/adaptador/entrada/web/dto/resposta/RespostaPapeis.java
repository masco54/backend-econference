package com.econference.autenticacao.adaptador.entrada.web.dto.resposta;

import java.util.Set;

public record RespostaPapeis(
        Set<String> papeis
) {
}
