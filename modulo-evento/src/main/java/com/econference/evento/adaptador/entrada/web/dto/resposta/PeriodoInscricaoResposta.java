package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.time.Instant;

public record PeriodoInscricaoResposta(
        Instant inicio,
        Instant termino,
        Instant prorrogacao,
        Instant encerramentoEfetivo) {
}
