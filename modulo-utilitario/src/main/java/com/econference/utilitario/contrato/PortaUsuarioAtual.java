package com.econference.utilitario.contrato;

import java.util.Set;
import java.util.UUID;

public interface PortaUsuarioAtual {

    UsuarioAtual obterUsuarioAtual();

    record UsuarioAtual(UUID id, Set<String> papeis) {
    }
}
