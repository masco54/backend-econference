package com.econference.autenticacao.aplicacao.porta.entrada;

import java.util.UUID;

public interface CasoUsoRegistrarUsuario {

    ResultadoRegistro registrar(String primeiroNome, String sobrenome, String email, String senha,
                                String telefone, String tokenConvite, String tokenCoorganizador);

    record ResultadoRegistro(UUID usuarioId, boolean revisorVinculado, boolean coorganizadorVinculado) {
    }
}
