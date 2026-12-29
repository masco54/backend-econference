package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.evento.dominio.ImagemSite;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioImagemSite implements PortaRepositorioImagemSite {

    private final RepositorioImagemSiteJpa repositorioJpa;

    @Override
    public ImagemSite salvar(ImagemSite imagem) {
        return repositorioJpa.save(imagem);
    }

    @Override
    public Optional<ImagemSite> buscarPorId(UUID imagemId) {
        return repositorioJpa.findById(imagemId);
    }

    @Override
    public boolean existeDoEvento(UUID imagemId, UUID eventoId) {
        return repositorioJpa.existsByIdAndEventoId(imagemId, eventoId);
    }

    @Override
    public List<ImagemSite> listarDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoId(eventoId);
    }
}
