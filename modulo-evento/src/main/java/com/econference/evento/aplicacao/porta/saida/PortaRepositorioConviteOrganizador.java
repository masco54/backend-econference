package com.econference.evento.aplicacao.porta.saida;

import java.util.UUID;

public interface PortaRepositorioConviteOrganizador {

    boolean existeAceitoDoUsuario(UUID eventoId, UUID usuarioId);
}
