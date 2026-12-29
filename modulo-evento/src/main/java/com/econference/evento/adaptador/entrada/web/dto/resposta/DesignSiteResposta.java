package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.util.UUID;

/** Schema {@code DesignSite} (SPEC-API-50). {@code bannerUrl} é nulo quando não há banner. */
public record DesignSiteResposta(
        String corPrimaria,
        String corSecundaria,
        String corTexto,
        String corFundo,
        UUID bannerImagemId,
        String bannerUrl,
        int bannerFocoX,
        int bannerFocoY,
        SecoesResposta secoes) {

    public record SecoesResposta(boolean sobre, boolean botaoInscricao, boolean noticias, boolean paginas) {}
}
