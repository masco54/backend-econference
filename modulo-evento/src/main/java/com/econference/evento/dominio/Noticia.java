package com.econference.evento.dominio;

import com.econference.utilitario.dominio.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** Notícia do site do evento (SPEC-DAD-08). Criada sempre em RASCUNHO. */
@Entity
@Table(name = "noticias", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Noticia extends EntidadeBase {

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "conteudo", nullable = false, length = 100000)
    private String conteudo;

    @Column(name = "capa_imagem_id")
    private UUID capaImagemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false, length = 20)
    private SituacaoNoticia situacao;

    @Column(name = "publicada_em")
    private Instant publicadaEm;

    @Column(name = "criado_por", nullable = false, updatable = false)
    private UUID criadoPor;

    public static Noticia criar(UUID eventoId, String titulo, String conteudo, UUID capaImagemId, UUID criadoPor) {
        Noticia noticia = new Noticia();
        noticia.eventoId = eventoId;
        noticia.titulo = titulo;
        noticia.conteudo = conteudo;
        noticia.capaImagemId = capaImagemId;
        noticia.situacao = SituacaoNoticia.RASCUNHO;
        noticia.criadoPor = criadoPor;
        return noticia;
    }

    /** Capa nula mantém a capa atual (SPEC-API-17). A situação não muda. */
    public void atualizar(String titulo, String conteudo, UUID capaImagemId) {
        this.titulo = titulo;
        this.conteudo = conteudo;
        if (capaImagemId != null) {
            this.capaImagemId = capaImagemId;
        }
    }

    /** Primeira publicação grava {@code publicadaEm}; republicar mantém a data original (SPEC-RN-19). */
    public void publicar(Instant agora) {
        this.situacao = SituacaoNoticia.PUBLICADA;
        if (this.publicadaEm == null) {
            this.publicadaEm = agora;
        }
    }

    /** Volta a rascunho e mantém {@code publicadaEm} para uma republicação futura. */
    public void despublicar() {
        this.situacao = SituacaoNoticia.RASCUNHO;
    }
}
