package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.ConviteOrganizador;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioConviteOrganizador {

    boolean existeAceitoDoUsuario(UUID eventoId, UUID usuarioId);

    Optional<ConviteOrganizador> buscarPorEventoEEmail(UUID eventoId, String email);

    Optional<ConviteOrganizador> buscarPorEventoEId(UUID eventoId, UUID conviteId);

    /** Convites do evento, do mais recente para o mais antigo. */
    List<ConviteOrganizador> listarDoEvento(UUID eventoId);

    ConviteOrganizador salvar(ConviteOrganizador convite);
}
