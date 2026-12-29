package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.util.UUID;

public record ImagemSiteResposta(UUID id, String url, String tipoMidia, long tamanho) {}
