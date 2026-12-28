package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;

public record RequisicaoAceiteConvite(@NotBlank String token) {
}
