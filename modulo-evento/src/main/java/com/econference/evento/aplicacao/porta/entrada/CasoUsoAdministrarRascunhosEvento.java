package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.PaginaEventos;

import java.util.UUID;

public interface CasoUsoAdministrarRascunhosEvento {

    PaginaEventos listarRascunhosVencidos(int pagina, int tamanho);

    void excluirRascunhoVencido(UUID eventoId);
}
