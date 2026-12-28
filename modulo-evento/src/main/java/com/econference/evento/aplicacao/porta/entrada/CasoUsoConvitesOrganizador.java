package com.econference.evento.aplicacao.porta.entrada;

import org.springframework.http.ResponseCookie;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public interface CasoUsoConvitesOrganizador {

    ConsultaConvite consultar(String token);

    ResultadoAtivacao ativar(ComandoAtivacao comando);

    ResultadoAceite aceitarLogado(UUID usuarioId, String token);

    record ResultadoAceite(UUID eventoId, String nomeEvento) {
    }

    record ConsultaConvite(String nomeEvento, String email, String situacao, Instant expiraEm, boolean possuiConta) {
    }

    record ComandoAtivacao(String token, String primeiroNome, String sobrenome, String senha) {
    }

    record ResultadoAtivacao(UUID eventoId, UUID usuarioId, String primeiroNome, String sobrenome, String email,
                             boolean emailVerificado, Set<String> papeis, ResponseCookie cookie) {
    }
}
