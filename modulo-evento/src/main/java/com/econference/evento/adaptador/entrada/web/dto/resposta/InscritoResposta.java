package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;

import java.time.Instant;
import java.util.UUID;

/** Schema {@code Inscrito} (SPEC §8.3, API-33). Visível só ao organizador do evento. */
public record InscritoResposta(
        UUID id,
        String primeiroNome,
        String sobrenome,
        String email,
        UUID modalidadeId,
        String modalidadeNome,
        Instant inscritoEm
) {

    public static InscritoResposta de(CasoUsoInscricao.InscritoResumo resumo) {
        var inscricao = resumo.inscricao();
        return new InscritoResposta(inscricao.getId(), inscricao.getPrimeiroNome(), inscricao.getSobrenome(),
                inscricao.getEmail(), inscricao.getModalidadeId(), resumo.modalidadeNome(),
                inscricao.getCriadoEm());
    }
}
