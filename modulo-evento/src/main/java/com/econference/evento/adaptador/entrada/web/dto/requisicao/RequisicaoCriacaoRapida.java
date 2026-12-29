package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RequisicaoCriacaoRapida(
        @NotBlank @Size(min = 2, max = 50) String primeiroNome,
        @NotBlank @Size(min = 2, max = 50) String sobrenome,
        @NotBlank @Size(min = 5, max = 200) String nomeEvento,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String senha,
        @NotBlank @Pattern(regexp = "CONGRESSO|CONFERENCIA|SIMPOSIO|CICLO_DE_PALESTRAS|SEMINARIO|WORKSHOP|ENCONTRO")
        String tipoEvento
) {
}
