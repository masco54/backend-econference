package com.econference.evento.dominio;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Semente do link de acompanhamento da inscriÃ§Ã£o (SPEC-DEC-04). O token Ã© {@code Base64URL(HMAC-SHA256(segredo, semente))}
 * e nunca Ã© guardado: o banco recebe a semente e o SHA-256 do token.
 */
public record TokenInscricao(String semente, String hash) {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static TokenInscricao gerar(String segredo) {
        byte[] bytesSemente = new byte[32];
        ALEATORIO.nextBytes(bytesSemente);
        String semente = Base64.getUrlEncoder().withoutPadding().encodeToString(bytesSemente);
        return new TokenInscricao(semente, hashDe(tokenDe(segredo, semente)));
    }

    /** Recalcula o token bruto a partir da semente guardada; o token em si nunca fica no banco. */
    public static String tokenDe(String segredo, String semente) {
        byte[] bytesSemente = Base64.getUrlDecoder().decode(semente);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(segredo, bytesSemente));
    }

    private static byte[] hmac(String segredo, byte[] semente) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(semente);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 indisponÃ­vel", e);
        }
    }

    /** SHA-256 hexadecimal do token; é a chave de busca no banco, pois o token bruto não é guardado. */
    public static String hashDe(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponÃ­vel", e);
        }
    }

    @Override
    public String toString() {
        return "TokenInscricao[hash=" + hash + "]";
    }
}
