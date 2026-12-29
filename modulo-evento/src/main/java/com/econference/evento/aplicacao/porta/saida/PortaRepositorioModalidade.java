package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.ModalidadeInscricao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioModalidade {

    ModalidadeInscricao salvar(ModalidadeInscricao modalidade);

    Optional<ModalidadeInscricao> buscarDoEvento(UUID modalidadeId, UUID eventoId);

    List<ModalidadeInscricao> listarDoEvento(UUID eventoId);

    /** Só modalidades ativas, por {@code ordem} (SPEC-API-43). */
    List<ModalidadeInscricao> listarAtivasDoEvento(UUID eventoId);
}
