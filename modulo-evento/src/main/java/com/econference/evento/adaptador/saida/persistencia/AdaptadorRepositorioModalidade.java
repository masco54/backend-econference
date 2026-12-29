package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.dominio.ModalidadeInscricao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioModalidade implements PortaRepositorioModalidade {

    private final RepositorioModalidadeJpa repositorioJpa;

    @Override
    public ModalidadeInscricao salvar(ModalidadeInscricao modalidade) {
        return repositorioJpa.save(modalidade);
    }

    @Override
    public Optional<ModalidadeInscricao> buscarDoEvento(UUID modalidadeId, UUID eventoId) {
        return repositorioJpa.findByIdAndEventoId(modalidadeId, eventoId);
    }

    @Override
    public List<ModalidadeInscricao> listarDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoIdOrderByOrdemAscCriadoEmAsc(eventoId);
    }

    @Override
    public List<ModalidadeInscricao> listarAtivasDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoIdAndAtivaTrueOrderByOrdemAscCriadoEmAsc(eventoId);
    }

    @Override
    public boolean reservarVaga(UUID modalidadeId, UUID eventoId) {
        return repositorioJpa.reservarVaga(modalidadeId, eventoId) == 1;
    }
}
