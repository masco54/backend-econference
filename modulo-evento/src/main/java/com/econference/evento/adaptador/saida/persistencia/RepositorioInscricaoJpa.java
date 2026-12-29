package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.Inscricao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioInscricaoJpa extends JpaRepository<Inscricao, UUID> {

    Optional<Inscricao> findByEventoIdAndEmail(UUID eventoId, String email);

    Optional<Inscricao> findByHashToken(String hashToken);

    List<Inscricao> findByEventoIdOrderByCriadoEmAscIdAsc(UUID eventoId);

    Page<Inscricao> findByEventoId(UUID eventoId, Pageable pageable);

    @Modifying
    @Query("update Inscricao i set i.emailEnviadoEm = :enviadoEm where i.id = :id")
    int marcarEmailEnviado(@Param("id") UUID id, @Param("enviadoEm") Instant enviadoEm);
}
