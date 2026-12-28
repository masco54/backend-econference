package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaMeusEventos;

import java.util.UUID;

public interface CasoUsoConsultarEventos {

    PaginaMeusEventos listarMeusEventos(int pagina, int tamanho);

    Evento obterMeuEvento(UUID eventoId);
}
