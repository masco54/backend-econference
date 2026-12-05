package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.dominio.SessaoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioSessaoUsuarioJpa extends JpaRepository<SessaoUsuario, UUID> {

    Optional<SessaoUsuario> findByHashTokenAndInvalidadoEmIsNull(String hashToken);

    @Modifying
    @Query("UPDATE SessaoUsuario s SET s.invalidadoEm = :now WHERE s.usuario.id = :userId AND s.invalidadoEm IS NULL")
    int invalidateAllByUserId(UUID userId, Instant now);
}
