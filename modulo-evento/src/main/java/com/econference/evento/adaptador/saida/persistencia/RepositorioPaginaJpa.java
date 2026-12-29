package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.SituacaoPagina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioPaginaJpa extends JpaRepository<Pagina, UUID> {

    Optional<Pagina> findByIdAndEventoId(UUID id, UUID eventoId);

    List<Pagina> findByEventoIdOrderByOrdemAscCriadoEmAsc(UUID eventoId);

    boolean existsByEventoIdAndEndereco(UUID eventoId, String endereco);

    Optional<Pagina> findByEventoIdAndEnderecoAndSituacao(UUID eventoId, String endereco, SituacaoPagina situacao);

    boolean existsByEventoIdAndEnderecoAndIdNot(UUID eventoId, String endereco, UUID id);

    @Query("select coalesce(max(p.ordem), -1) + 1 from Pagina p where p.eventoId = :eventoId")
    int proximaOrdem(@Param("eventoId") UUID eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p.id from Pagina p where p.eventoId = :eventoId order by p.id")
    List<UUID> bloquearIdsDoEvento(@Param("eventoId") UUID eventoId);
}
