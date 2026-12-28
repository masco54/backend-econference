package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorEvento;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoPeriodoInscricao;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoProrrogacao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PeriodoInscricaoResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoPeriodoInscricao;
import com.econference.evento.dominio.PeriodoInscricao;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Período de inscrição do evento (SPEC-API-08 a 10). */
@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/periodo-inscricao")
@RequiredArgsConstructor
public class ControladorPeriodoInscricao {

    private final CasoUsoPeriodoInscricao periodoInscricao;
    private final MapeadorEvento mapeador;

    @GetMapping
    public PeriodoInscricaoResposta consultarPeriodo(@PathVariable UUID eventoId) {
        return mapeador.paraPeriodoResposta(periodoInscricao.consultarPeriodo(eventoId));
    }

    @PutMapping
    public PeriodoInscricaoResposta substituirPeriodo(@PathVariable UUID eventoId,
                                                      @RequestBody RequisicaoPeriodoInscricao requisicao) {
        PeriodoInscricao periodo = new PeriodoInscricao(
                requisicao.inicio(), requisicao.termino(), requisicao.prorrogacao());
        return mapeador.paraPeriodoResposta(periodoInscricao.substituirPeriodo(eventoId, periodo));
    }

    @PutMapping("/prorrogacao")
    public PeriodoInscricaoResposta alterarProrrogacao(@PathVariable UUID eventoId,
                                                       @RequestBody RequisicaoProrrogacao requisicao) {
        return mapeador.paraPeriodoResposta(
                periodoInscricao.alterarProrrogacao(eventoId, requisicao.prorrogacao()));
    }
}
