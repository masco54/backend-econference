package com.econference.evento.dominio;

import java.time.Instant;

public record PeriodoInscricao(Instant inicio, Instant termino, Instant prorrogacao) {

    public Instant encerramentoEfetivo() {
        return prorrogacao != null ? prorrogacao : termino;
    }
}
