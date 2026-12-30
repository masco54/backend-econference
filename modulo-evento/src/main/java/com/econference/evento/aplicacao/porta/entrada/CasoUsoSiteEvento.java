package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ConteudoSite;
import com.econference.evento.dominio.DesignSite;
import com.econference.evento.dominio.DisponibilidadeEndereco;
import com.econference.evento.dominio.Evento;

import java.util.UUID;

public interface CasoUsoSiteEvento {

    Evento definirEndereco(UUID eventoId, String enderecoInformado);

    DisponibilidadeEndereco verificarDisponibilidade(UUID eventoId, String enderecoInformado);

    String sugerirEndereco(UUID eventoId);

    DesignSite consultarDesign(UUID eventoId);

    Evento definirDesign(UUID eventoId, DesignSite design);

    ConteudoSite consultarConteudo(UUID eventoId);

    Evento definirConteudo(UUID eventoId, ConteudoSite conteudo);
}
