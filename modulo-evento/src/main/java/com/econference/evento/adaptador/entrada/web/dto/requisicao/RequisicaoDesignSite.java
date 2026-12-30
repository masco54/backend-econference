package com.econference.evento.adaptador.entrada.web.dto.requisicao;

import java.util.List;
import java.util.UUID;

/** Corpo de {@code PUT /api/v1/eventos/{id}/site/design} (SPEC-API-50, SPEC-API-51).
 * {@code secoes} informa cada seção com ativação e ordem; ausente assume todas ativas na ordem padrão.
 * {@code template} ausente assume {@code MODERNO}. */
public record RequisicaoDesignSite(
        String corPrimaria,
        String corSecundaria,
        String corTexto,
        String corFundo,
        UUID bannerImagemId,
        Integer bannerFocoX,
        Integer bannerFocoY,
        List<SecaoRequisicao> secoes,
        String template) {

    public record SecaoRequisicao(String chave, boolean ativa, int ordem) {}
}
