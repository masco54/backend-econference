package com.econference.evento.adaptador.entrada.web.dto.requisicao;

/** Corpo de {@code PUT /api/v1/eventos/{id}/site/conteudo}. Campos em branco são limpos. */
public record RequisicaoConteudoSite(
        String headline,
        String subheadline,
        String sobre,
        String objetivos,
        String contatoEmail,
        String contatoTelefone,
        String metaDescricao,
        String rodape) {}
