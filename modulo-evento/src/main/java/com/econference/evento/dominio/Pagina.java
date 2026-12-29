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

/** Página do site do evento (SPEC-DAD-09). Criada sempre em RASCUNHO. */
@Entity
@Table(name = "paginas", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pagina extends EntidadeBase {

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
    private SituacaoPagina situacao;

    @Column(name = "publicada_em")
    private Instant publicadaEm;

    @Column(name = "criado_por", nullable = false, updatable = false)
    private UUID criadoPor;

    @Column(name = "endereco", nullable = false, length = 60)
    private String endereco;

    @Column(name = "ordem", nullable = false)
    private int ordem;

    public static Pagina criar(UUID eventoId, String titulo, String conteudo, UUID capaImagemId,
                               String endereco, int ordem, UUID criadoPor) {
        Pagina pagina = new Pagina();
        pagina.eventoId = eventoId;
        pagina.titulo = titulo;
        pagina.conteudo = conteudo;
        pagina.capaImagemId = capaImagemId;
        pagina.situacao = SituacaoPagina.RASCUNHO;
        pagina.endereco = endereco;
        pagina.ordem = ordem;
        pagina.criadoPor = criadoPor;
        return pagina;
    }

    /** Primeira publicação grava {@code publicadaEm}; republicar mantém a data original (SPEC-RN-19). */
    public void publicar(Instant agora) {
        this.situacao = SituacaoPagina.PUBLICADA;
        if (this.publicadaEm == null) {
            this.publicadaEm = agora;
        }
    }

    public void despublicar() {
        this.situacao = SituacaoPagina.RASCUNHO;
    }

    public void posicionar(int ordem) {
        this.ordem = ordem;
    }

    /** Endereço e ordem nulos mantêm os atuais; capa nula mantém a capa (SPEC-API-24). A situação não muda. */
    public void atualizar(String titulo, String conteudo, UUID capaImagemId, String endereco, Integer ordem) {
        this.titulo = titulo;
        this.conteudo = conteudo;
        if (capaImagemId != null) {
            this.capaImagemId = capaImagemId;
        }
        if (endereco != null) {
            this.endereco = endereco;
        }
        if (ordem != null) {
            this.ordem = ordem;
        }
    }
}
