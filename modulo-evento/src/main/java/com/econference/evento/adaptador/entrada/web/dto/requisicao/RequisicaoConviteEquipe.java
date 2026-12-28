package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequisicaoConviteEquipe(@NotBlank @Email @Size(max = 255) String email) {
}
