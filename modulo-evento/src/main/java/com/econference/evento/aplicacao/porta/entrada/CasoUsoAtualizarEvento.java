package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ConfiguracaoBasicaEvento;
import com.econference.evento.dominio.Evento;

import java.util.UUID;

public interface CasoUsoAtualizarEvento {

    Evento atualizarConfiguracaoBasica(UUID eventoId, ConfiguracaoBasicaEvento configuracao);
}
