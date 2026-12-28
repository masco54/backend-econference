package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.AuditoriaEquipe;

public interface PortaRepositorioAuditoriaEquipe {

    void registrar(AuditoriaEquipe registro);
}
