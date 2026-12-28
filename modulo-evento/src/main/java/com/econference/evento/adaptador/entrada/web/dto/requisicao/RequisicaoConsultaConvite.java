package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;

public record RequisicaoConsultaConvite(@NotBlank String token) {
}
