package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioSessaoUsuario;
import com.econference.autenticacao.dominio.SessaoUsuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioSessaoUsuario implements PortaRepositorioSessaoUsuario {

    private final RepositorioSessaoUsuarioJpa jpaRepository;

    @Override
    public SessaoUsuario save(SessaoUsuario session) {
        return jpaRepository.save(session);
    }

    @Override
    public Optional<SessaoUsuario> findActiveByTokenHash(String tokenHash) {
        return jpaRepository.findByHashTokenAndInvalidadoEmIsNull(tokenHash);
    }

    @Override
    @Transactional
    public int invalidateAllByUserId(UUID userId) {
        return jpaRepository.invalidateAllByUserId(userId, Instant.now());
    }
}
