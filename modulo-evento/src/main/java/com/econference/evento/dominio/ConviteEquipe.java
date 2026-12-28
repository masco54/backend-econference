package com.econference.evento.dominio;

import java.time.Instant;
import java.util.UUID;

/** Visão de um convite da equipe, já com a situação exibida (EXPIRADO derivado). */
public record ConviteEquipe(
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
