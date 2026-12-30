package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.util.List;
import java.util.UUID;

/** Schema {@code DesignSite} (SPEC-API-50, SPEC-API-51). {@code bannerUrl} é nulo quando não há banner.
 * {@code secoes} vem na ordem de exibição. */
public record DesignSiteResposta(
        String corPrimaria,
        String corSecundaria,
        String corTexto,
        String corFundo,
        UUID bannerImagemId,
        String bannerUrl,
        int bannerFocoX,
        int bannerFocoY,
        List<SecaoResposta> secoes,
        String template) {

    public record SecaoResposta(String chave, boolean ativa, int ordem) {}
}
