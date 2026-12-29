package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RequisicaoInscricao(
        @NotNull UUID modalidadeId,
        @NotBlank @Size(max = 50) String primeiroNome,
        @NotBlank @Size(max = 50) String sobrenome,
        @NotBlank @Size(max = 255) @Email String email,
        @NotNull @AssertTrue Boolean aceitePrivacidade
) {
}
