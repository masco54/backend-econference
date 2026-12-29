package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.evento.InscricaoConfirmada;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class OuvinteInscricaoConfirmada {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoConfirmar(InscricaoConfirmada evento) {
        log.info("inscricao_confirmada eventoId={} inscricaoId={} modalidadeId={}",
                evento.eventoId(), evento.inscricaoId(), evento.modalidadeId());
    }
}
