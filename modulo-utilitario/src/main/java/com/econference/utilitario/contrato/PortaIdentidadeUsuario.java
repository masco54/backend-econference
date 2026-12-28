package com.econference.utilitario.contrato;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PortaIdentidadeUsuario {

    Optional<IdentidadeUsuario> findById(UUID userId);

    record IdentidadeUsuario(UUID id, String firstName, String lastName, String email, boolean emailVerificado,
                             Set<String> roles) {
    }
}
