package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.SituacaoNoticia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RepositorioNoticiaJpa extends JpaRepository<Noticia, UUID> {

    Optional<Noticia> findByIdAndEventoId(UUID id, UUID eventoId);

    Page<Noticia> findByEventoId(UUID eventoId, Pageable pageable);

    Page<Noticia> findByEventoIdAndSituacao(UUID eventoId, SituacaoNoticia situacao, Pageable pageable);
}
