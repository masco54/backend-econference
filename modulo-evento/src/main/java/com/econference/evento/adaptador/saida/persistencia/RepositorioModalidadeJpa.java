package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.ModalidadeInscricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioModalidadeJpa extends JpaRepository<ModalidadeInscricao, UUID> {

    Optional<ModalidadeInscricao> findByIdAndEventoId(UUID id, UUID eventoId);

    List<ModalidadeInscricao> findByEventoIdOrderByOrdemAscCriadoEmAsc(UUID eventoId);

    List<ModalidadeInscricao> findByEventoIdAndAtivaTrueOrderByOrdemAscCriadoEmAsc(UUID eventoId);
}
