package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.Inscricao;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioInscricao {

    Optional<Inscricao> buscarPorEmailNoEvento(UUID eventoId, String email);

    /** Grava e envia ao banco na hora; violaÃ§Ã£o de {@code UNIQUE (evento_id, email)} lanÃ§a {@code DataIntegrityViolationException}. */
    Inscricao salvarConfirmando(Inscricao inscricao);

    void registrarEnvioEmail(UUID inscricaoId, Instant enviadoEm);

    Optional<Inscricao> buscarPorHashToken(String hashToken);
}
