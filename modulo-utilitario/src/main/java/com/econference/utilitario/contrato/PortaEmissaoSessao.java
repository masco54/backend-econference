package com.econference.utilitario.contrato;

import org.springframework.http.ResponseCookie;

import java.util.UUID;

public interface PortaEmissaoSessao {

    ResponseCookie emitirSessao(UUID usuarioId);
}
