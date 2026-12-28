package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.dominio.SituacaoConvite;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioConviteOrganizador implements PortaRepositorioConviteOrganizador {

    private final RepositorioConviteOrganizadorJpa repositorioJpa;

    @Override
    public boolean existeAceitoDoUsuario(UUID eventoId, UUID usuarioId) {
        return repositorioJpa.existsByEventoIdAndUsuarioIdAndSituacao(eventoId, usuarioId, SituacaoConvite.ACEITO);
    }
}
