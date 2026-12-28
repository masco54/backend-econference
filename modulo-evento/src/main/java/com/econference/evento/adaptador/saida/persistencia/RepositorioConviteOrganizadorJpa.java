package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.dominio.ConviteOrganizador;
import com.econference.evento.dominio.SituacaoConvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioConviteOrganizadorJpa extends JpaRepository<ConviteOrganizador, UUID> {

    boolean existsByEventoIdAndUsuarioIdAndSituacao(UUID eventoId, UUID usuarioId, SituacaoConvite situacao);

    Optional<ConviteOrganizador> findByEventoIdAndEmail(UUID eventoId, String email);

    Optional<ConviteOrganizador> findByIdAndEventoId(UUID id, UUID eventoId);

    Optional<ConviteOrganizador> findByHashToken(String hashToken);

    List<ConviteOrganizador> findByEventoIdOrderByConvidadoEmDesc(UUID eventoId);
}
