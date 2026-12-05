package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioUsuario implements PortaRepositorioUsuario {

    private final RepositorioUsuarioJpa jpaRepository;

    @Override
    public Usuario save(Usuario user) {
        return jpaRepository.save(user);
    }

    @Override
    public Optional<Usuario> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<Usuario> findByEmail(String email) {
        return jpaRepository.findByEmail(email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }
}
