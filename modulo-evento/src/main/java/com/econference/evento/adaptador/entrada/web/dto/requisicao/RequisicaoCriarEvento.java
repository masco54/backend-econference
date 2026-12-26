package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RequisicaoCriarEvento(
        @NotBlank @Size(min = 5, max = 200) String nome,
        @NotBlank @Pattern(regexp = "CONGRESSO|CONFERENCIA|SIMPOSIO|CICLO_DE_PALESTRAS|SEMINARIO|WORKSHOP|ENCONTRO")
        String tipo,
        @Pattern(regexp = "PRESENCIAL|ONLINE|HIBRIDO") String formato
) {
}
