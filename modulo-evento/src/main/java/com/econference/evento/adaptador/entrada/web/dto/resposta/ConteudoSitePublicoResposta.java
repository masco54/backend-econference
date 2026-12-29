package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Respostas públicas de notícias e páginas do site (SPEC-API-40 a 42). */
public final class ConteudoSitePublicoResposta {

    private ConteudoSitePublicoResposta() {
    }

    public record NoticiaResumoPublicaResposta(UUID id, String titulo, String capaImagemUrl, Instant publicadaEm) {
    }

    public record PaginaNoticiasPublicaResposta(
            List<NoticiaResumoPublicaResposta> itens,
            int pagina,
            int tamanho,
            long totalItens,
            int totalPaginas
    ) {
    }

    public record NoticiaPublicaResposta(UUID id, String titulo, String conteudo, String capaImagemUrl,
                                         Instant publicadaEm) {
    }

    public record PaginaPublicaResposta(String endereco, String titulo, String conteudo, String capaImagemUrl) {
    }

    /** Disponibilidade pública de modalidade (SPEC-API-43, SPEC-QA-12). */
    public enum DisponibilidadeModalidade {
        DISPONIVEL, ESGOTADA
    }

    public record ModalidadePublicaResposta(UUID id, String nome, String tipo, BigDecimal preco,
                                            DisponibilidadeModalidade disponibilidade) {
    }
}
