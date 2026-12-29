package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.utilitario.contrato.DadosInscricaoEmail;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public class ModelosEmail {

  private static final String VERIFICATION_TEMPLATE_PATH = "templates/email/verification-email.html";
  private static final String PASSWORD_RESET_TEMPLATE_PATH = "templates/email/password-reset-email.html";
  private static final String CONVITE_EQUIPE_TEMPLATE_PATH = "templates/email/convite-equipe-email.html";
  private static final String INSCRICAO_CONFIRMADA_TEMPLATE_PATH = "templates/email/inscricao-confirmada-email.html";
  private static final String EVENT_TITLE_PLACEHOLDER = "{{EVENT_TITLE}}";
  private static final String MODALIDADE_PLACEHOLDER = "{{MODALIDADE}}";
  private static final String PERIODO_PLACEHOLDER = "{{PERIOD}}";
  private static final String PAYMENT_NOTE_PLACEHOLDER = "{{PAYMENT_NOTE}}";
  private static final DateTimeFormatter FORMATO_DATA_SAO_PAULO =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));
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

  public static String inscricaoConfirmada(DadosInscricaoEmail dados, ConfiguracaoEmail emailConfig) {
    String linkAcompanhamento = emailConfig.getBaseUrl() + "/inscricao#token=" + dados.tokenBruto();
    String avisoPagamento = dados.modalidadePaga()
        ? "Esta modalidade \u00e9 paga, mas nenhuma cobran\u00e7a foi feita nesta inscri\u00e7\u00e3o."
        : "";
    Map<String, String> valores = new LinkedHashMap<>();
    valores.put(EVENT_TITLE_PLACEHOLDER, HtmlUtils.htmlEscape(safeValue(dados.tituloEvento())));
    valores.put(MODALIDADE_PLACEHOLDER, HtmlUtils.htmlEscape(safeValue(dados.nomeModalidade())));
    valores.put(PERIODO_PLACEHOLDER, HtmlUtils.htmlEscape(periodoEvento(dados.inicioEvento(), dados.terminoEvento())));
    valores.put(PAYMENT_NOTE_PLACEHOLDER, HtmlUtils.htmlEscape(avisoPagamento));
    valores.put(ACTION_URL_PLACEHOLDER, HtmlUtils.htmlEscape(linkAcompanhamento));
    valores.put(FIRST_NAME_PLACEHOLDER, HtmlUtils.htmlEscape(safeValue(dados.primeiroNome())));
    return renderTemplate(INSCRICAO_CONFIRMADA_TEMPLATE_PATH, valores);
  }

  private static String periodoEvento(Instant inicio, Instant termino) {
    if (inicio == null && termino == null) {
      return "a definir";
    }
    return formatarData(inicio) + " a " + formatarData(termino);
  }

  private static String formatarData(Instant instante) {
    return instante == null ? "a definir" : FORMATO_DATA_SAO_PAULO.format(instante);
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
