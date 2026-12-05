package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.aplicacao.porta.saida.PortaEnvioEmail;
import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdaptadorEnvioEmailSpring implements PortaEnvioEmail {

    private final JavaMailSender mailSender;
    private final ConfiguracaoEmail emailConfig;

    @Override
    @Async
    public void sendVerificationEmail(String to, String firstName, String token) {
        String subject = "Verificação de Email - eConference";
        String html = ModelosEmail.emailVerificacao(firstName, token, emailConfig);
        sendHtmlEmail(to, subject, html);
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String to, String firstName, String token) {
        String subject = "Redefinição de Senha - eConference";
        String html = ModelosEmail.emailRedefinicaoSenha(firstName, token, emailConfig);
        sendHtmlEmail(to, subject, html);
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent) {
        MDC.put("emailRecipient", to);
        MDC.put("emailSubject", subject);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(emailConfig.getFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);
            log.info("Email enviado com sucesso");
        } catch (MessagingException e) {
            log.error("Falha ao enviar email: {}", e.getMessage(), e);
        } finally {
            MDC.remove("emailRecipient");
            MDC.remove("emailSubject");
        }
    }
}
