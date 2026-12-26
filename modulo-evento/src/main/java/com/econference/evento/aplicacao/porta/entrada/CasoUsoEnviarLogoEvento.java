package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;

import java.util.UUID;

public interface CasoUsoEnviarLogoEvento {

    Evento enviarLogo(UUID eventoId, byte[] conteudo);
}
