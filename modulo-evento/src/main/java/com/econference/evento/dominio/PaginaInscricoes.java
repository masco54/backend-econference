package com.econference.evento.dominio;

import java.util.List;

public record PaginaInscricoes(List<Inscricao> itens, int pagina, int tamanho, long totalItens, int totalPaginas) {
}
