package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record RequisicaoOrdemPaginas(@NotNull List<UUID> paginaIds) {
}
