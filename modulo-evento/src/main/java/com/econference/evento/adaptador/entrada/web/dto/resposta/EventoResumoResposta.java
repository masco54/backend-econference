package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.time.Instant;
import java.util.UUID;

public record EventoResumoResposta(
        UUID id,
        String nome,
        String titulo,
        String tipo,
        String formato,
        String status,
        Instant dataInicio,
        Instant dataTermino,
        String logoUrl,
        Instant criadoEm,
        String enderecoSite,
        String papelNoEvento
) {
}
