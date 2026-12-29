package com.econference.evento.adaptador.saida.email;

import com.econference.evento.aplicacao.evento.InscricaoConfirmada;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioInscricao;
import com.econference.evento.dominio.TokenInscricao;
import com.econference.utilitario.contrato.DadosInscricaoEmail;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Instant;

/**
 * Envia o e-mail de confirmacao da inscricao depois do commit (SPEC-DEC-08). O token e recalculado
 * da semente guardada. Falhas sao registradas e nao desfazem a inscricao (SPEC-RN-27).
 */
@Component
@Slf4j
public class OuvinteInscricaoEmail {

    private final PortaNotificacaoEmail portaNotificacaoEmail;
    private final PortaRepositorioInscricao repositorioInscricao;
    private final Clock relogio;
    private final String tokenSegredo;

    public OuvinteInscricaoEmail(PortaNotificacaoEmail portaNotificacaoEmail,
                                 PortaRepositorioInscricao repositorioInscricao,
                                 Clock relogio,
                                 @Value("${app.inscricao.token-segredo}") String tokenSegredo) {
        this.portaNotificacaoEmail = portaNotificacaoEmail;
        this.repositorioInscricao = repositorioInscricao;
        this.relogio = relogio;
        this.tokenSegredo = tokenSegredo;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoConfirmar(InscricaoConfirmada evento) {
        try {
            String tokenBruto = TokenInscricao.tokenDe(tokenSegredo, evento.tokenSemente());
            portaNotificacaoEmail.enviarInscricaoConfirmada(new DadosInscricaoEmail(
                    evento.email(), evento.primeiroNome(), evento.tituloEvento(), evento.nomeModalidade(),
                    evento.modalidadePaga(), evento.inicioEvento(), evento.terminoEvento(), tokenBruto));
            repositorioInscricao.registrarEnvioEmail(evento.inscricaoId(), Instant.now(relogio));
            log.info("email_inscricao_enviado eventoId={} inscricaoId={}", evento.eventoId(), evento.inscricaoId());
        } catch (RuntimeException e) {
            log.warn("email_inscricao_falhou eventoId={} inscricaoId={} motivo={}",
                    evento.eventoId(), evento.inscricaoId(), e.getClass().getSimpleName());
        }
    }
}
