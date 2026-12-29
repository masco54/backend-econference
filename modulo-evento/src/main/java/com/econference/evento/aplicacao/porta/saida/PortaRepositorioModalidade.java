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

    /** Incremento atÃ´mico de {@code vagas_ocupadas} sÃ³ se a modalidade estiver ativa e com vaga; {@code false} quando nÃ£o hÃ¡ vaga. */
    boolean reservarVaga(UUID modalidadeId, UUID eventoId);
}
