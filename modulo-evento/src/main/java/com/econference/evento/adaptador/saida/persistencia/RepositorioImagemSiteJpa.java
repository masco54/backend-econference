package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.ImagemSite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RepositorioImagemSiteJpa extends JpaRepository<ImagemSite, UUID> {

    boolean existsByIdAndEventoId(UUID id, UUID eventoId);

    List<ImagemSite> findByEventoId(UUID eventoId);
}
