package com.econference.evento.adaptador.saida.email;

import com.econference.evento.aplicacao.evento.ConviteEquipeCriado;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envia o e-mail do convite depois do commit. Falhas são registradas e não desfazem o convite.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OuvinteConviteEquipeEmail {

    private final PortaNotificacaoEmail portaNotificacaoEmail;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoCriarConvite(ConviteEquipeCriado evento) {
        try {
            portaNotificacaoEmail.enviarConviteEquipe(evento.email(), evento.tokenBruto());
            log.info("convite_enviado eventoId={} conviteId={}", evento.eventoId(), evento.conviteId());
        } catch (RuntimeException e) {
            log.warn("email_convite_falhou eventoId={} conviteId={} motivo={}",
                    evento.eventoId(), evento.conviteId(), e.getClass().getSimpleName());
        }
    }
}
