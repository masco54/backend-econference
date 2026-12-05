package com.econference.autenticacao.aplicacao.porta.saida;

import com.econference.autenticacao.dominio.Usuario;

import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioUsuario {

    Usuario save(Usuario user);

    Optional<Usuario> findById(UUID id);

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
}
