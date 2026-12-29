package com.econference.evento.dominio;

import java.time.Instant;

/** Situação das inscrições exibida no site público (SPEC §8.3, {@code inscricao.situacao}). */
public enum SituacaoInscricaoSite {
    NAO_CONFIGURADAS,
    NAO_ABERTAS,
    ABERTAS,
    PRORROGADAS,
    ENCERRADAS;

    public static SituacaoInscricaoSite calcular(PeriodoInscricao periodo, StatusEvento status, Instant agora) {
        if (periodo.inicio() == null || periodo.termino() == null) {
            return NAO_CONFIGURADAS;
        }
        if (status == StatusEvento.ENCERRADO || agora.isAfter(periodo.encerramentoEfetivo())) {
            return ENCERRADAS;
        }
        if (agora.isBefore(periodo.inicio())) {
            return NAO_ABERTAS;
        }
        return periodo.prorrogacao() != null ? PRORROGADAS : ABERTAS;
    }
}
