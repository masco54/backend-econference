package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioAuditoriaEquipe;
import com.econference.evento.dominio.AuditoriaEquipe;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioAuditoriaEquipe implements PortaRepositorioAuditoriaEquipe {

    private final RepositorioAuditoriaEquipeJpa repositorioJpa;

    @Override
    public void registrar(AuditoriaEquipe registro) {
        repositorioJpa.save(registro);
    }
}
