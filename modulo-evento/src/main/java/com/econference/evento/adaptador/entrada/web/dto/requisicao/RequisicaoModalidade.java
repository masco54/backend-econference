package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RequisicaoModalidade(
        @NotBlank @Size(min = 1, max = 120) String nome,
        @NotBlank @Pattern(regexp = "GRATUITA|PAGA") String tipo,
        BigDecimal preco,
        @NotNull @Min(1) Integer quantidade,
        @NotNull Integer ordem,
        Boolean ativa
) {
}
