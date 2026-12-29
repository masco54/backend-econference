package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.Inscricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RepositorioInscricaoJpa extends JpaRepository<Inscricao, UUID> {

    boolean existsByEventoIdAndEmail(UUID eventoId, String email);
}
