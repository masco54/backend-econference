package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import java.util.UUID;

/** Corpo de {@code PUT /api/v1/eventos/{id}/site/design} (SPEC-API-50, SPEC-API-51).
 * Seções ausentes assumem exibição ativa; {@code template} ausente assume {@code MODERNO}. */
public record RequisicaoDesignSite(
        String corPrimaria,
        String corSecundaria,
        String corTexto,
        String corFundo,
        UUID bannerImagemId,
        Integer bannerFocoX,
        Integer bannerFocoY,
        SecoesRequisicao secoes,
        String template) {

    public record SecoesRequisicao(boolean sobre, boolean botaoInscricao, boolean noticias, boolean paginas) {}
}
