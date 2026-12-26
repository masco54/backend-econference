package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.FormatoEvento;
import com.econference.evento.dominio.TipoEvento;

public interface CasoUsoCriarRascunhoEvento {

    Evento criarRascunho(ComandoCriarRascunho comando);

    record ComandoCriarRascunho(String nome, TipoEvento tipo, FormatoEvento formato) {
    }
}
