package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaEventos;
import com.econference.evento.dominio.StatusEvento;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioEvento implements PortaRepositorioEvento {

    private final RepositorioEventoJpa repositorioJpa;

    @Override
    public Evento salvar(Evento evento) {
        return repositorioJpa.save(evento);
    }

    @Override
    public Optional<Evento> buscarDoOrganizador(UUID eventoId, UUID organizadorId) {
        return repositorioJpa.findByIdAndOrganizadorId(eventoId, organizadorId);
    }

    @Override
    public Optional<Evento> buscarPorId(UUID eventoId) {
        return repositorioJpa.findById(eventoId);
    }

    @Override
    public Optional<Evento> buscarPorIdComBloqueio(UUID eventoId) {
        return repositorioJpa.buscarComBloqueioPorId(eventoId);
    }

    @Override
    public Optional<Evento> buscarPorIdComBloqueioCompartilhado(UUID eventoId) {
        return repositorioJpa.buscarComBloqueioCompartilhadoPorId(eventoId);
    }

    @Override
    public boolean publicarSeRascunho(UUID eventoId, Instant publicadoEm) {
        return repositorioJpa.publicarSeRascunho(eventoId, publicadoEm) == 1;
    }

    @Override
    public boolean encerrarSePublicado(UUID eventoId, Instant encerradoEm) {
        return repositorioJpa.encerrarSePublicado(eventoId, encerradoEm) == 1;
    }

    @Override
    public List<UUID> listarIdsPublicadosVencidos(Instant agora) {
        return repositorioJpa.listarIdsPublicadosVencidos(agora);
    }

    @Override
    public PaginaEventos listarRascunhosCriadosAntesDe(Instant limite, int pagina, int tamanho) {
        Page<Evento> resultado = repositorioJpa.findByStatusAndCriadoEmLessThanEqual(StatusEvento.RASCUNHO, limite,
                PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.ASC, "criadoEm")));
        return new PaginaEventos(resultado.getContent(), pagina, tamanho,
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public boolean excluirSeRascunhoCriadoAntesDe(UUID eventoId, Instant limite) {
        return repositorioJpa.excluirSeRascunhoCriadoAntesDe(eventoId, limite) == 1;
    }

    @Override
    public void reservarEndereco(UUID eventoId, String endereco) {
        try {
            repositorioJpa.inserirEnderecoPublicado(endereco, eventoId);
        } catch (DataIntegrityViolationException excecao) {
            throw new ConflitoNegocioExcecao("ENDERECO_INDISPONIVEL", "Endereço já está em uso por outro evento");
        }
    }

    @Override
    public Optional<UUID> buscarEventoComEnderecoPublicado(String endereco) {
        return repositorioJpa.listarIdsComEnderecoPublicado(endereco).stream().findFirst();
    }

    @Override
    public List<UUID> listarIdsComEnderecoSite(String endereco) {
        return repositorioJpa.listarIdsComEnderecoSite(endereco);
    }

    @Override
    public PaginaEventos listarDoOrganizador(UUID organizadorId, int pagina, int tamanho) {
        Page<Evento> resultado = repositorioJpa.findByOrganizadorId(organizadorId,
                PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "criadoEm")));
        return new PaginaEventos(resultado.getContent(), pagina, tamanho,
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public PaginaEventos listarDoUsuario(UUID usuarioId, int pagina, int tamanho) {
        Page<Evento> resultado = repositorioJpa.listarDoUsuario(usuarioId,
                PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "criadoEm")));
        return new PaginaEventos(resultado.getContent(), pagina, tamanho,
                resultado.getTotalElements(), resultado.getTotalPages());
    }
}
