package com.econference.evento.dominio;

import java.util.List;

public record PaginaMeusEventos(List<ItemMeusEventos> itens, int pagina, int tamanho,
                                long totalItens, int totalPaginas) {
}
