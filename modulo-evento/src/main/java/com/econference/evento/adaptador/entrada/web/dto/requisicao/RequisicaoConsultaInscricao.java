package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Token vai no corpo, nunca no caminho da URL (SPEC-DEC-11). */
public record RequisicaoConsultaInscricao(
        @NotBlank @Size(max = 100) String token
) {
}
