package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.dominio.ConviteOrganizador;
import com.econference.evento.dominio.SituacaoConvite;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioConviteOrganizador implements PortaRepositorioConviteOrganizador {

    private final RepositorioConviteOrganizadorJpa repositorioJpa;

    @Override
    public boolean existeAceitoDoUsuario(UUID eventoId, UUID usuarioId) {
        return repositorioJpa.existsByEventoIdAndUsuarioIdAndSituacao(eventoId, usuarioId, SituacaoConvite.ACEITO);
    }

    @Override
    public Optional<ConviteOrganizador> buscarPorEventoEEmail(UUID eventoId, String email) {
        return repositorioJpa.findByEventoIdAndEmail(eventoId, email);
    }

    @Override
    public Optional<ConviteOrganizador> buscarPorEventoEId(UUID eventoId, UUID conviteId) {
        return repositorioJpa.findByIdAndEventoId(conviteId, eventoId);
    }

    @Override
    public Optional<ConviteOrganizador> buscarPorHashToken(String hashToken) {
        return repositorioJpa.findByHashToken(hashToken);
    }

    @Override
    public List<ConviteOrganizador> listarDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoIdOrderByConvidadoEmDesc(eventoId);
    }

    @Override
    public ConviteOrganizador salvar(ConviteOrganizador convite) {
        return repositorioJpa.save(convite);
    }
}
