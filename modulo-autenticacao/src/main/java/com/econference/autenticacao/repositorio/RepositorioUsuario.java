package com.econference.autenticacao.repositorio;

import com.econference.autenticacao.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * @deprecated Use {@link com.econference.autenticacao.adaptador.saida.persistencia.RepositorioUsuarioJpa}
 * e {@link com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario} no lugar.
 */
@Deprecated
public interface RepositorioUsuario extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
}
