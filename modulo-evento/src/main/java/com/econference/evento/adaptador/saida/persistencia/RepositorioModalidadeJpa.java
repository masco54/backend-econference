package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.ModalidadeInscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioModalidadeJpa extends JpaRepository<ModalidadeInscricao, UUID> {

    Optional<ModalidadeInscricao> findByIdAndEventoId(UUID id, UUID eventoId);

    List<ModalidadeInscricao> findByEventoIdOrderByOrdemAscCriadoEmAsc(UUID eventoId);

    List<ModalidadeInscricao> findByEventoIdAndAtivaTrueOrderByOrdemAscCriadoEmAsc(UUID eventoId);

    @Modifying
    @Query(value = "update evento.modalidades_inscricao set vagas_ocupadas = vagas_ocupadas + 1 "
            + "where id = :id and evento_id = :eventoId and ativa = true and vagas_ocupadas < quantidade",
            nativeQuery = true)
    int reservarVaga(@Param("id") UUID id, @Param("eventoId") UUID eventoId);
}
