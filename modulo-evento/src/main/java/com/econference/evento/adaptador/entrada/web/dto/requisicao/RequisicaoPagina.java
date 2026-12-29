package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RequisicaoPagina(
        @NotBlank @Size(max = 200) String titulo,
        @NotNull String conteudo,
        UUID capaImagemId,
        @Size(min = 1, max = 60) String endereco,
        @Min(0) Integer ordem
) {
}
