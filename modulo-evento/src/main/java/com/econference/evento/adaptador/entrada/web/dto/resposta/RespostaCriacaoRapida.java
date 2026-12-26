package com.econference.evento.adaptador.entrada.web.dto.resposta;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriacaoRapida.ResultadoCriacaoRapida;

import java.util.Set;
import java.util.UUID;

public record RespostaCriacaoRapida(
        UUID usuarioId,
        UUID eventoId,
        String status,
        UsuarioCriado usuario
) {

    public static RespostaCriacaoRapida de(ResultadoCriacaoRapida resultado) {
        var conta = resultado.conta();
        return new RespostaCriacaoRapida(
                conta.usuarioId(),
                resultado.evento().getId(),
                resultado.evento().getStatus().name(),
                new UsuarioCriado(conta.usuarioId(), conta.primeiroNome(), conta.sobrenome(),
                        conta.email(), conta.emailVerificado(), conta.papeis()));
    }

    public record UsuarioCriado(
            UUID id,
            String primeiroNome,
            String sobrenome,
            String email,
            boolean emailVerificado,
            Set<String> papeis
    ) {
    }
}
