package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RequisicaoNoticia(
        @NotBlank @Size(max = 200) String titulo,
        @NotNull String conteudo,
        UUID capaImagemId
) {
}
