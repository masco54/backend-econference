package com.econference.autenticacao.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RequisicaoRegistro(
        @NotBlank @Size(min = 2, max = 50) String firstName,
        @NotBlank @Size(min = 2, max = 50) String lastName,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @Pattern(regexp = "^$|^\\+?[1-9]\\d{10,14}$") String phone,
        String invitationToken,
        String coOrganizerToken
) {
}
