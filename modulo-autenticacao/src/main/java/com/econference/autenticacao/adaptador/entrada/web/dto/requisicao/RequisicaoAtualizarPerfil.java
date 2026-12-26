package com.econference.autenticacao.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RequisicaoAtualizarPerfil(
        @Size(min = 2, max = 50, message = "O nome deve ter entre 2 e 50 caracteres")
        String primeiroNome,

        @Size(min = 2, max = 50, message = "O sobrenome deve ter entre 2 e 50 caracteres")
        String sobrenome,

        @Pattern(regexp = "^\\+?[1-9]\\d{10,14}$", message = "O telefone deve ser um número internacional válido")
        String telefone
) {
}
