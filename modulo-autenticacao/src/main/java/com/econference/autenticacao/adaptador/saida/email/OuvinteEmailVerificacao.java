package com.econference.autenticacao.adaptador.saida.email;

import com.econference.autenticacao.aplicacao.evento.EmailVerificacaoSolicitado;
import com.econference.autenticacao.aplicacao.porta.saida.PortaEnvioEmail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OuvinteEmailVerificacao {

    private final PortaEnvioEmail portaEnvioEmail;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoSolicitarVerificacao(EmailVerificacaoSolicitado evento) {
        portaEnvioEmail.sendVerificationEmail(evento.email(), null, evento.token());
    }
}
