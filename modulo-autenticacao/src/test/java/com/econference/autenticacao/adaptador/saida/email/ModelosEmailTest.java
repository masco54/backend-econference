package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelosEmailTest {

    @Test
    void emailVerificacaoDeveSubstituirMarcadores() {
        ConfiguracaoEmail emailConfig = construirConfiguracaoEmail();

        String html = ModelosEmail.emailVerificacao("Marco", "verification-token", emailConfig);

        assertTrue(html.contains("Olá Marco,"));
        assertTrue(html.contains("http://localhost:3000/verify-email?token=verification-token"));
        assertTrue(html.contains("24 horas"));
        assertFalse(html.contains("{{FIRST_NAME}}"));
        assertFalse(html.contains("{{ACTION_URL}}"));
        assertFalse(html.contains("{{EXPIRY_HOURS}}"));
    }

    @Test
    void emailRedefinicaoSenhaDeveSubstituirMarcadores() {
        ConfiguracaoEmail emailConfig = construirConfiguracaoEmail();

        String html = ModelosEmail.emailRedefinicaoSenha("Marco", "reset-token", emailConfig);

        assertTrue(html.contains("Olá Marco,"));
        assertTrue(html.contains("http://localhost:3000/reset-password?token=reset-token"));
        assertTrue(html.contains("2 hora(s)"));
        assertFalse(html.contains("{{FIRST_NAME}}"));
        assertFalse(html.contains("{{ACTION_URL}}"));
        assertFalse(html.contains("{{EXPIRY_HOURS}}"));
    }

    @Test
    void conviteEquipeDeveMontarLinkComTokenNoFragmentoEEscaparValores() {
        ConfiguracaoEmail emailConfig = construirConfiguracaoEmail();

        String html = ModelosEmail.conviteEquipe("abc123", emailConfig);

        assertTrue(html.contains("href=\"http://localhost:3000/convite#token=abc123\""));
        assertFalse(html.contains("{{ACTION_URL}}"));
        assertTrue(ModelosEmail.conviteEquipe("<b>\"x\"", emailConfig).contains("&lt;b&gt;&quot;x&quot;"));
    }

    private ConfiguracaoEmail construirConfiguracaoEmail() {
        ConfiguracaoEmail emailConfig = new ConfiguracaoEmail();
        emailConfig.setBaseUrl("http://localhost:3000");
        emailConfig.setVerificationExpiryHours(24);
        emailConfig.setResetTokenExpiryHours(2);
        return emailConfig;
    }
}
