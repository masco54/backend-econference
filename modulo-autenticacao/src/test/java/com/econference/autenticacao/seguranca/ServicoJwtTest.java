package com.econference.autenticacao.seguranca;

import com.econference.autenticacao.configuracao.ConfiguracaoJwt;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ServicoJwtTest {

    @Test
    void doisTokensDoMesmoUsuarioNoMesmoSegundoSaoDiferentes() {
        byte[] segredo = new byte[32];
        new SecureRandom().nextBytes(segredo);
        ConfiguracaoJwt configuracao = new ConfiguracaoJwt();
        configuracao.setSecret(Base64.getEncoder().encodeToString(segredo));
        ServicoJwt servico = new ServicoJwt(configuracao);
        UUID usuarioId = UUID.randomUUID();

        String primeiro = servico.generateToken(usuarioId, Set.of("participante"));
        String segundo = servico.generateToken(usuarioId, Set.of("participante"));

        assertNotEquals(primeiro, segundo);
        assertEquals(usuarioId, servico.extractUserId(segundo));
    }
}
