package com.econference.utilitario.contrato;

import java.util.UUID;

/** Contas de participantes criadas ou consultadas pelo fluxo de convite de equipe. */
public interface PortaContaConvidado {

    /** Verifica existência de conta pelo e-mail, sem diferenciar maiúsculas. */
    boolean existeContaPorEmail(String email);

    /** Cria conta PARTICIPANTE verificada. Falha com conflito se o e-mail já existir. */
    UUID criarContaParticipante(String email, String primeiroNome, String sobrenome, String senha);
}
