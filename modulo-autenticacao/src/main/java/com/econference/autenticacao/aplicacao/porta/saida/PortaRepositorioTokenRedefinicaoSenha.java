package com.econference.autenticacao.aplicacao.porta.saida;

import com.econference.autenticacao.dominio.TokenRedefinicaoSenha;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioTokenRedefinicaoSenha {

    TokenRedefinicaoSenha save(TokenRedefinicaoSenha token);

    Optional<TokenRedefinicaoSenha> findByToken(String token);

    List<TokenRedefinicaoSenha> findActiveByUserId(UUID userId);
}
