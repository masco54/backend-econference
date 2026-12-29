package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ImagemSite;

import java.util.UUID;

public interface CasoUsoEnviarImagemSite {

    ImagemSite enviarImagem(UUID eventoId, byte[] conteudo);
}
