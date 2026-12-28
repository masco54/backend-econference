package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.dominio.SituacaoConviteExibida;

import java.time.Instant;
import java.util.UUID;

public record ConviteResposta(
        UUID conviteId,
        String email,
        SituacaoConviteExibida situacao,
        Instant convidadoEm,
        Instant enviadoEm,
        Instant expiraEm,
        Instant aceitoEm,
        Instant revogadoEm
) {
}
