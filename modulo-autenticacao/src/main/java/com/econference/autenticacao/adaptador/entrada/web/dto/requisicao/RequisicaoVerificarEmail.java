package com.econference.autenticacao.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;

public record RequisicaoVerificarEmail(
        @NotBlank String token
) {
}
