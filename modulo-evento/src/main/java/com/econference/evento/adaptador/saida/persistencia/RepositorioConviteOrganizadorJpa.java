package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.ConviteOrganizador;
import com.econference.evento.dominio.SituacaoConvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RepositorioConviteOrganizadorJpa extends JpaRepository<ConviteOrganizador, UUID> {

    boolean existsByEventoIdAndUsuarioIdAndSituacao(UUID eventoId, UUID usuarioId, SituacaoConvite situacao);
}
