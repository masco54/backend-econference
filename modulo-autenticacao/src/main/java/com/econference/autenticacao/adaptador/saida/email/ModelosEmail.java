package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class ModelosEmail {

  private static final String VERIFICATION_TEMPLATE_PATH = "templates/email/verification-email.html";
  private static final String PASSWORD_RESET_TEMPLATE_PATH = "templates/email/password-reset-email.html";
  private static final String CONVITE_EQUIPE_TEMPLATE_PATH = "templates/email/convite-equipe-email.html";
  private static final String FIRST_NAME_PLACEHOLDER = "{{FIRST_NAME}}";
  private static final String ACTION_URL_PLACEHOLDER = "{{ACTION_URL}}";
  private static final String EXPIRY_HOURS_PLACEHOLDER = "{{EXPIRY_HOURS}}";

  private ModelosEmail() {
  }

  public static String emailVerificacao(String firstName, String token, ConfiguracaoEmail emailConfig) {
    String verificationUrl = emailConfig.getBaseUrl() + "/verify-email?token=" + token;
    return renderTemplate(
        VERIFICATION_TEMPLATE_PATH,
        Map.of(
            FIRST_NAME_PLACEHOLDER, safeValue(firstName),
            ACTION_URL_PLACEHOLDER, safeValue(verificationUrl),
            EXPIRY_HOURS_PLACEHOLDER, String.valueOf(emailConfig.getVerificationExpiryHours())));
  }

  public static String emailRedefinicaoSenha(String firstName, String token, ConfiguracaoEmail emailConfig) {
    String resetUrl = emailConfig.getBaseUrl() + "/reset-password?token=" + token;
    return renderTemplate(
        PASSWORD_RESET_TEMPLATE_PATH,
        Map.of(
            FIRST_NAME_PLACEHOLDER, safeValue(firstName),
            ACTION_URL_PLACEHOLDER, safeValue(resetUrl),
            EXPIRY_HOURS_PLACEHOLDER, String.valueOf(emailConfig.getResetTokenExpiryHours())));
  }

  public static String conviteEquipe(String tokenBruto, ConfiguracaoEmail emailConfig) {
    String conviteUrl = emailConfig.getBaseUrl() + "/convite#token=" + tokenBruto;
    return renderTemplate(
        CONVITE_EQUIPE_TEMPLATE_PATH,
        Map.of(ACTION_URL_PLACEHOLDER, HtmlUtils.htmlEscape(conviteUrl)));
  }

  private static String renderTemplate(String templatePath, Map<String, String> replacements) {
    String renderedTemplate = loadTemplate(templatePath);
    for (Map.Entry<String, String> replacement : replacements.entrySet()) {
      renderedTemplate = renderedTemplate.replace(replacement.getKey(), replacement.getValue());
    }
    return renderedTemplate;
  }

  private static String loadTemplate(String templatePath) {
    ClassPathResource resource = new ClassPathResource(templatePath);
    try (InputStream inputStream = resource.getInputStream()) {
      return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException exception) {
      throw new IllegalStateException("Falha ao carregar o modelo de email: " + templatePath, exception);
    }
  }

  private static String safeValue(String value) {
    return value == null ? "" : value;
  }
}
