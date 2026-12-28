package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.AuditoriaEquipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RepositorioAuditoriaEquipeJpa extends JpaRepository<AuditoriaEquipe, UUID> {
}
