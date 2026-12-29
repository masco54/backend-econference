package com.econference.evento.dominio;

import java.util.Optional;

/** Formatos aceitos para imagens do site, detectados pelo conteúdo (SPEC-SEG-07). */
public enum FormatoImagem {

    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg"),
    WEBP("webp", "image/webp");

    private final String extensao;
    private final String tipoMidia;

    FormatoImagem(String extensao, String tipoMidia) {
        this.extensao = extensao;
        this.tipoMidia = tipoMidia;
    }

    public String extensao() {
        return extensao;
    }

    public String tipoMidia() {
        return tipoMidia;
    }

    public static Optional<FormatoImagem> detectar(byte[] c) {
        if (c.length >= 8 && (c[0] & 0xFF) == 0x89 && c[1] == 'P' && c[2] == 'N' && c[3] == 'G'
                && c[4] == 0x0D && c[5] == 0x0A && c[6] == 0x1A && c[7] == 0x0A) {
            return Optional.of(PNG);
        }
        if (c.length >= 3 && (c[0] & 0xFF) == 0xFF && (c[1] & 0xFF) == 0xD8 && (c[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        if (c.length >= 12 && c[0] == 'R' && c[1] == 'I' && c[2] == 'F' && c[3] == 'F'
                && c[8] == 'W' && c[9] == 'E' && c[10] == 'B' && c[11] == 'P') {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }
}
