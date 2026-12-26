package com.econference.evento.dominio;

import java.time.Instant;

public record ConfiguracaoBasicaEvento(
        String nome,
        String titulo,
        String sigla,
        String tema,
        TipoEvento tipo,
        FormatoEvento formato,
        Instant dataInicioUtc,
        Instant dataTerminoUtc,
        String localNome,
        String localEndereco) {
}
