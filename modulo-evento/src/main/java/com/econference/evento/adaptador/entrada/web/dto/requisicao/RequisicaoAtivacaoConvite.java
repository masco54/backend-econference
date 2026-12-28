package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequisicaoAtivacaoConvite(
        @NotBlank String token,
        @NotBlank @Size(min = 2, max = 50) String primeiroNome,
        @NotBlank @Size(min = 2, max = 50) String sobrenome,
        @NotBlank @Size(min = 8, max = 100) String senha
) {
}
