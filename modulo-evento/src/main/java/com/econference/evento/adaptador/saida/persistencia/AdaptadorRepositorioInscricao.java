package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioInscricao;
import com.econference.evento.dominio.Inscricao;
import com.econference.evento.dominio.PaginaInscricoes;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioInscricao implements PortaRepositorioInscricao {

    private final RepositorioInscricaoJpa repositorioJpa;

    @Override
    public Optional<Inscricao> buscarPorEmailNoEvento(UUID eventoId, String email) {
        return repositorioJpa.findByEventoIdAndEmail(eventoId, email);
    }

    @Override
    public Optional<Inscricao> buscarPorHashToken(String hashToken) {
        return repositorioJpa.findByHashToken(hashToken);
    }

    @Override
    public PaginaInscricoes listarDoEvento(UUID eventoId, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho,
                Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Inscricao> resultado = repositorioJpa.findByEventoId(eventoId, pageable);
        return new PaginaInscricoes(resultado.getContent(), resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public List<Inscricao> listarTodosDoEvento(UUID eventoId) {
        return repositorioJpa.findByEventoIdOrderByCriadoEmAscIdAsc(eventoId);
    }

    @Override
    @Transactional
    public void registrarEnvioEmail(UUID inscricaoId, Instant enviadoEm) {
        repositorioJpa.marcarEmailEnviado(inscricaoId, enviadoEm);
    }

    @Override
    public Inscricao salvarConfirmando(Inscricao inscricao) {
        return repositorioJpa.saveAndFlush(inscricao);
    }
}
