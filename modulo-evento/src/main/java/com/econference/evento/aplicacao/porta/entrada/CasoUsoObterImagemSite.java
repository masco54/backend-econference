package com.econference.evento.aplicacao.porta.entrada;

import java.util.UUID;

public interface CasoUsoObterImagemSite {

    ArquivoImagem obterImagem(UUID imagemId);

    record ArquivoImagem(byte[] conteudo, String tipoMidia) {}
}
