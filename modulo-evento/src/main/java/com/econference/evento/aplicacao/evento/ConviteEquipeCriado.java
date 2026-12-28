package com.econference.evento.aplicacao.evento;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento interno, em memória, publicado após gravar um convite. Carrega o token bruto
 * apenas para o envio de e-mail (S07); por isso não é exibido em toString.
 */
public record ConviteEquipeCriado(UUID eventoId, UUID conviteId, String email, String tokenBruto, Instant expiraEm) {

    @Override
    public String toString() {
        return "ConviteEquipeCriado[eventoId=" + eventoId + ", conviteId=" + conviteId + ", expiraEm=" + expiraEm + "]";
    }
}
