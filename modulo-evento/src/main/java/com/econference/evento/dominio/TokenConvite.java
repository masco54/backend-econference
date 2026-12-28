package com.econference.evento.dominio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Token de convite: o valor bruto vai somente ao e-mail; o banco guarda apenas o hash SHA-256. */
public record TokenConvite(String valor, String hash) {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static TokenConvite gerar() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new TokenConvite(valor, hashDe(valor));
    }

    public static String hashDe(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    @Override
    public String toString() {
        return "TokenConvite[hash=" + hash + "]";
    }
}
