package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.util.List;

public record PaginaInscritosResposta(
        List<InscritoResposta> itens,
        int pagina,
        int tamanho,
        long totalItens,
        int totalPaginas
) {
}
