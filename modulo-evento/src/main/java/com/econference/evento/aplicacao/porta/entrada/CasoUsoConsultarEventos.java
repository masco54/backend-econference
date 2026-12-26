package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaEventos;

import java.util.UUID;

public interface CasoUsoConsultarEventos {

    PaginaEventos listarMeusEventos(int pagina, int tamanho);

    Evento obterMeuEvento(UUID eventoId);
}
