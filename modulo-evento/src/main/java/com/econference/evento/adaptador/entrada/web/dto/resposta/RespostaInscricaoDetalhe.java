package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.StatusEvento;
import com.econference.evento.dominio.TipoModalidade;

import java.math.BigDecimal;
import java.time.Instant;

/** Detalhe da própria inscrição para o link de acompanhamento (SPEC-API-32, schema InscricaoDetalhe). */
public record RespostaInscricaoDetalhe(
        String situacao,
        String email,
        String modalidadeNome,
        TipoModalidade tipoModalidade,
        BigDecimal valor,
        boolean cobrado,
        Instant inscritoEm,
        String primeiroNome,
        String sobrenome,
        EventoDaInscricao evento
) {

    public static RespostaInscricaoDetalhe de(CasoUsoInscricao.Detalhe detalhe) {
        var inscricao = detalhe.inscricao();
        var modalidade = detalhe.modalidade();
        Evento evento = detalhe.evento();
        return new RespostaInscricaoDetalhe(
                inscricao.getSituacao().name(),
                inscricao.getEmail(),
                modalidade.getNome(),
                modalidade.getTipo(),
                inscricao.getValor(),
                inscricao.isCobrado(),
                inscricao.getCriadoEm(),
                inscricao.getPrimeiroNome(),
                inscricao.getSobrenome(),
                new EventoDaInscricao(evento.getNome(), evento.getTitulo(), evento.getEnderecoSite(),
                        evento.getStatus(), evento.getDataInicioUtc(), evento.getDataTerminoUtc()));
    }

    public record EventoDaInscricao(
            String nome,
            String titulo,
            String enderecoSite,
            StatusEvento status,
            Instant dataInicio,
            Instant dataTermino
    ) {
    }
}
