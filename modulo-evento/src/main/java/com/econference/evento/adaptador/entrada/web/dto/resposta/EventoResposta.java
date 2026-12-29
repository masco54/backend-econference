package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.time.Instant;
import java.util.UUID;

public record EventoResposta(
        UUID id,
        String nome,
        String titulo,
        String sigla,
        String tema,
        String tipo,
        String formato,
        String status,
        Instant dataInicio,
        Instant dataTermino,
        String localNome,
        String localEndereco,
        String logoUrl,
        Instant publicadoEm,
        Instant encerradoEm,
        Instant criadoEm,
        Instant atualizadoEm,
        String temaSite,
        String enderecoSite,
        String papelNoEvento
) {
}
