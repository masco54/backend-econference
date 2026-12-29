package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioNoticia;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.SituacaoNoticia;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioNoticia implements PortaRepositorioNoticia {

    private final RepositorioNoticiaJpa repositorioJpa;

    @Override
    public Noticia salvar(Noticia noticia) {
        return repositorioJpa.save(noticia);
    }

    @Override
    public Optional<Noticia> buscarDoEvento(UUID eventoId, UUID noticiaId) {
        return repositorioJpa.findByIdAndEventoId(noticiaId, eventoId);
    }

    @Override
    public PaginaNoticias listarDoEvento(UUID eventoId, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "criadoEm"));
        var resultado = repositorioJpa.findByEventoId(eventoId, pageable);
        return new PaginaNoticias(resultado.getContent(), resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public PaginaNoticias listarPublicadasDoEvento(UUID eventoId, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "publicadaEm"));
        var resultado = repositorioJpa.findByEventoIdAndSituacao(eventoId, SituacaoNoticia.PUBLICADA, pageable);
        return new PaginaNoticias(resultado.getContent(), resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public void excluir(Noticia noticia) {
        repositorioJpa.delete(noticia);
    }
}
