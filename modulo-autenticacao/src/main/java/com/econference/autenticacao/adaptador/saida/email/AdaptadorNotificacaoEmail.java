package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.utilitario.contrato.DadosInscricaoEmail;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdaptadorNotificacaoEmail implements PortaNotificacaoEmail {

    private static final String ASSUNTO_CONVITE_EQUIPE = "Convite para a equipe do evento - eConference";
    private static final String ASSUNTO_INSCRICAO_CONFIRMADA = "Inscricao confirmada - eConference";

    private final JavaMailSender mailSender;
    private final ConfiguracaoEmail emailConfig;

    @Override
    public void enviarConviteEquipe(String destinatario, String tokenBruto) {
        String html = ModelosEmail.conviteEquipe(tokenBruto, emailConfig);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(emailConfig.getFrom());
            helper.setTo(destinatario);
            helper.setSubject(ASSUNTO_CONVITE_EQUIPE);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new MailPreparationException("Falha ao montar o e-mail de convite", e);
        }
    }

    @Override
    public void enviarInscricaoConfirmada(DadosInscricaoEmail dados) {
        String html = ModelosEmail.inscricaoConfirmada(dados, emailConfig);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(emailConfig.getFrom());
            helper.setTo(dados.destinatario());
            helper.setSubject(ASSUNTO_INSCRICAO_CONFIRMADA);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new MailPreparationException("Falha ao montar o e-mail de inscricao", e);
        }
    }
}
