package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioPagina;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.SituacaoPagina;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioPagina implements PortaRepositorioPagina {

    private final RepositorioPaginaJpa repositorioJpa;

    @Override
    public Pagina salvar(Pagina pagina) {
        return repositorioJpa.save(pagina);
    }

    @Override
    public Optional<Pagina> buscarDoEvento(UUID eventoId, UUID paginaId) {
        return repositorioJpa.findByIdAndEventoId(paginaId, eventoId);
    }

    @Override
    public List<Pagina> listarDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoIdOrderByOrdemAscCriadoEmAsc(eventoId);
    }

    @Override
    public Optional<Pagina> buscarPublicadaPorEndereco(UUID eventoId, String endereco) {
        return repositorioJpa.findByEventoIdAndEnderecoAndSituacao(eventoId, endereco, SituacaoPagina.PUBLICADA);
    }

    @Override
    public boolean existeEnderecoNoEvento(UUID eventoId, String endereco, UUID excetoId) {
        return excetoId == null
                ? repositorioJpa.existsByEventoIdAndEndereco(eventoId, endereco)
                : repositorioJpa.existsByEventoIdAndEnderecoAndIdNot(eventoId, endereco, excetoId);
    }

    @Override
    public int proximaOrdem(UUID eventoId) {
        return repositorioJpa.proximaOrdem(eventoId);
    }

    @Override
    public void excluir(Pagina pagina) {
        repositorioJpa.delete(pagina);
    }

    @Override
    public void bloquearPaginasDoEvento(UUID eventoId) {
        repositorioJpa.bloquearIdsDoEvento(eventoId);
    }
}
