package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.SituacaoPagina;

import java.time.Instant;
import java.util.UUID;

public record PaginaResposta(
        UUID id,
        String titulo,
        String endereco,
        int ordem,
        SituacaoPagina situacao,
        String capaImagemUrl,
        Instant publicadaEm,
        Instant criadoEm,
        Instant atualizadoEm,
        String conteudo,
        UUID capaImagemId
) {

    public static PaginaResposta de(Pagina pagina) {
        return new PaginaResposta(pagina.getId(), pagina.getTitulo(), pagina.getEndereco(), pagina.getOrdem(),
                pagina.getSituacao(), NoticiaResumoResposta.urlCapa(pagina.getCapaImagemId()),
                pagina.getPublicadaEm(), pagina.getCriadoEm(), pagina.getAtualizadoEm(), pagina.getConteudo(),
                pagina.getCapaImagemId());
    }
}
