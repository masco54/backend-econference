package com.econference.evento.adaptador.saida.persistencia;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioInscricao;
import com.econference.evento.dominio.Inscricao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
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
    @Transactional
    public void registrarEnvioEmail(UUID inscricaoId, Instant enviadoEm) {
        repositorioJpa.marcarEmailEnviado(inscricaoId, enviadoEm);
    }

    @Override
    public Inscricao salvarConfirmando(Inscricao inscricao) {
        return repositorioJpa.saveAndFlush(inscricao);
    }
}
