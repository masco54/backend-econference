package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.SituacaoNoticia;

import java.time.Instant;
import java.util.UUID;

public record NoticiaResposta(
        UUID id,
        String titulo,
        SituacaoNoticia situacao,
        String capaImagemUrl,
        Instant publicadaEm,
        Instant criadoEm,
        Instant atualizadoEm,
        String conteudo,
        UUID capaImagemId
) {

    public static NoticiaResposta de(Noticia noticia) {
        return new NoticiaResposta(noticia.getId(), noticia.getTitulo(), noticia.getSituacao(),
                NoticiaResumoResposta.urlCapa(noticia.getCapaImagemId()), noticia.getPublicadaEm(),
                noticia.getCriadoEm(), noticia.getAtualizadoEm(), noticia.getConteudo(),
                noticia.getCapaImagemId());
    }
}
