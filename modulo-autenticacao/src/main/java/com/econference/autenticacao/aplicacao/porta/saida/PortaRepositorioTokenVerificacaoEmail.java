package com.econference.autenticacao.aplicacao.porta.saida;

import com.econference.autenticacao.dominio.TokenVerificacaoEmail;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioTokenVerificacaoEmail {

    TokenVerificacaoEmail save(TokenVerificacaoEmail token);

    Optional<TokenVerificacaoEmail> findByToken(String token);

    List<TokenVerificacaoEmail> findActiveByUserId(UUID userId);
}
