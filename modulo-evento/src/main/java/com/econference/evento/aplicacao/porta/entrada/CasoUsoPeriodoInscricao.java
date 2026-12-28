package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PeriodoInscricao;

import java.time.Instant;
import java.util.UUID;

public interface CasoUsoPeriodoInscricao {

    Evento consultarPeriodo(UUID eventoId);

    Evento substituirPeriodo(UUID eventoId, PeriodoInscricao periodo);

    Evento alterarProrrogacao(UUID eventoId, Instant prorrogacao);
}
