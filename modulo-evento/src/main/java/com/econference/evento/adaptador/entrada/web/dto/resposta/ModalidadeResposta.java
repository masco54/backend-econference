package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.math.BigDecimal;
import java.util.UUID;

public record ModalidadeResposta(
        UUID id,
        String nome,
        String tipo,
        BigDecimal preco,
        int quantidade,
        int ordem,
        boolean ativa,
        int vagasOcupadas
) {
}
