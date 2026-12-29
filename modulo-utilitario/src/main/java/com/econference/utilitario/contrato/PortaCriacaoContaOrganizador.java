package com.econference.utilitario.contrato;

import java.util.Set;
import java.util.UUID;

public interface PortaCriacaoContaOrganizador {

    ContaCriada criarContaOrganizador(String primeiroNome, String sobrenome, String email, String senha);

    record ContaCriada(UUID usuarioId, String primeiroNome, String sobrenome, String email,
                       boolean emailVerificado, Set<String> papeis) {
    }
}
