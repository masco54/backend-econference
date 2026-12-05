package com.econference.autenticacao.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RequisicaoLogin(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
