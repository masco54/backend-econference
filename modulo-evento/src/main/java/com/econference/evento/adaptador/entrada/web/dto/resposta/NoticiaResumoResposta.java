package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.SituacaoNoticia;

import java.time.Instant;
import java.util.UUID;

public record NoticiaResumoResposta(
        UUID id,
        String titulo,
        SituacaoNoticia situacao,
        String capaImagemUrl,
        Instant publicadaEm,
        Instant criadoEm,
        Instant atualizadoEm
) {

    static String urlCapa(UUID capaImagemId) {
        return capaImagemId == null ? null : "/api/v1/imagens/" + capaImagemId;
    }

    public static NoticiaResumoResposta de(Noticia noticia) {
        return new NoticiaResumoResposta(noticia.getId(), noticia.getTitulo(), noticia.getSituacao(),
                urlCapa(noticia.getCapaImagemId()), noticia.getPublicadaEm(), noticia.getCriadoEm(),
                noticia.getAtualizadoEm());
    }
}
