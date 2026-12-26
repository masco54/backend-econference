package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.StatusEvento;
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

public interface RepositorioEventoJpa extends JpaRepository<Evento, UUID> {

    Optional<Evento> findByIdAndOrganizadorId(UUID id, UUID organizadorId);

    Page<Evento> findByOrganizadorId(UUID organizadorId, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Evento e set e.status = com.econference.evento.dominio.StatusEvento.PUBLICADO, "
            + "e.publicadoEm = :publicadoEm, e.atualizadoEm = :publicadoEm "
            + "where e.id = :eventoId and e.status = com.econference.evento.dominio.StatusEvento.RASCUNHO")
    int publicarSeRascunho(@Param("eventoId") UUID eventoId, @Param("publicadoEm") Instant publicadoEm);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Evento e set e.status = com.econference.evento.dominio.StatusEvento.ENCERRADO, "
            + "e.encerradoEm = :encerradoEm, e.atualizadoEm = :encerradoEm "
            + "where e.id = :eventoId and e.status = com.econference.evento.dominio.StatusEvento.PUBLICADO")
    int encerrarSePublicado(@Param("eventoId") UUID eventoId, @Param("encerradoEm") Instant encerradoEm);

    @Query("select e.id from Evento e "
            + "where e.status = com.econference.evento.dominio.StatusEvento.PUBLICADO and e.dataTerminoUtc < :agora")
    List<UUID> listarIdsPublicadosVencidos(@Param("agora") Instant agora);

    Page<Evento> findByStatusAndCriadoEmLessThanEqual(StatusEvento status, Instant limite, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Evento e where e.id = :eventoId "
            + "and e.status = com.econference.evento.dominio.StatusEvento.RASCUNHO and e.criadoEm <= :limite")
    int excluirSeRascunhoCriadoAntesDe(@Param("eventoId") UUID eventoId, @Param("limite") Instant limite);
}
