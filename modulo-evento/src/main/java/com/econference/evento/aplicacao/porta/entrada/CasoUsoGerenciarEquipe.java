package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ConviteEquipe;

import java.util.List;
import java.util.UUID;

public interface CasoUsoGerenciarEquipe {

    List<ConviteEquipe> listar(UUID eventoId);

    ConviteEquipe convidar(UUID eventoId, String email);

    ConviteEquipe reenviar(UUID eventoId, UUID conviteId);

    ConviteEquipe revogar(UUID eventoId, UUID conviteId);
}
