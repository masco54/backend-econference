package com.econference.evento.adaptador.entrada.web.dto.resposta;

/** Schema {@code ConteudoSite} (SPEC-API-52). Campos não preenchidos são nulos. */
public record ConteudoSiteResposta(
        String headline,
        String subheadline,
        String sobre,
        String objetivos,
        String contatoEmail,
        String contatoTelefone,
        String metaDescricao,
        String rodape) {}
