package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record RequisicaoAtualizarEvento(
        @NotBlank @Size(min = 5, max = 200) String nome,
        @Size(min = 5, max = 200) String titulo,
        @Size(max = 20) String sigla,
        @Size(min = 10, max = 500) String tema,
        @NotBlank @Pattern(regexp = "CONGRESSO|CONFERENCIA|SIMPOSIO|CICLO_DE_PALESTRAS|SEMINARIO|WORKSHOP|ENCONTRO")
        String tipo,
        @Pattern(regexp = "PRESENCIAL|ONLINE|HIBRIDO") String formato,
        Instant dataInicio,
        Instant dataTermino,
        @Size(max = 200) String localNome,
        @Size(max = 300) String localEndereco
) {
}
