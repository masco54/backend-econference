package com.econference.autenticacao.aplicacao.porta.saida;

import com.econference.autenticacao.dominio.SessaoUsuario;

import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioSessaoUsuario {

    SessaoUsuario save(SessaoUsuario session);

    Optional<SessaoUsuario> findActiveByTokenHash(String tokenHash);

    int invalidateAllByUserId(UUID userId);
}
