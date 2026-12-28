package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import java.time.Instant;

public record RequisicaoPeriodoInscricao(Instant inicio, Instant termino, Instant prorrogacao) {
}
