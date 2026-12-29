package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.dominio.Inscricao;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.TipoModalidade;

import java.math.BigDecimal;
import java.time.Instant;

/** InscriÃ§Ã£o confirmada, sem token (SPEC-API-31). {@code valor} sÃ³ existe em modalidade paga. */
public record RespostaInscricaoCriada(
        String situacao,
        String email,
        String modalidadeNome,
        TipoModalidade tipoModalidade,
        BigDecimal valor,
        boolean cobrado,
        Instant inscritoEm
) {

    public static RespostaInscricaoCriada de(Inscricao inscricao, ModalidadeInscricao modalidade) {
        return new RespostaInscricaoCriada(
                inscricao.getSituacao().name(),
                inscricao.getEmail(),
                modalidade.getNome(),
                modalidade.getTipo(),
                inscricao.getValor(),
                inscricao.isCobrado(),
                inscricao.getCriadoEm());
    }
}
