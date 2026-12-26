package com.econference.evento.aplicacao.porta.entrada;

import java.util.UUID;

public interface CasoUsoObterLogoEvento {

    ArquivoLogo obterLogo(UUID eventoId);

    record ArquivoLogo(byte[] conteudo, String tipoMidia) {}
}
