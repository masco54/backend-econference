package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.ImagemSite;

import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioImagemSite {

    ImagemSite salvar(ImagemSite imagem);

    Optional<ImagemSite> buscarPorId(UUID imagemId);

    boolean existeDoEvento(UUID imagemId, UUID eventoId);
}
