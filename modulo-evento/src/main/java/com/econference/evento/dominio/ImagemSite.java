package com.econference.evento.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** Imagem de conteúdo ou capa do site (SPEC-DAD-10). Arquivo gravado com nome UUID em disco local (SPEC-DEC-10). */
@Entity
@Table(name = "imagens_site", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ImagemSite {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "arquivo", nullable = false, length = 100, updatable = false)
    private String arquivo;

    @Column(name = "tipo_midia", nullable = false, length = 20, updatable = false)
    private String tipoMidia;

    @Column(name = "tamanho", nullable = false, updatable = false)
    private long tamanho;

    @Column(name = "criado_por", nullable = false, updatable = false)
    private UUID criadoPor;

    public static ImagemSite registrar(UUID eventoId, String arquivo, String tipoMidia, long tamanho, UUID criadoPor) {
        ImagemSite imagem = new ImagemSite();
        imagem.id = UUID.randomUUID();
        imagem.eventoId = eventoId;
        imagem.arquivo = arquivo;
        imagem.tipoMidia = tipoMidia;
        imagem.tamanho = tamanho;
        imagem.criadoPor = criadoPor;
        return imagem;
    }
}
