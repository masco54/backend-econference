package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenRedefinicaoSenha;
import com.econference.autenticacao.dominio.TokenRedefinicaoSenha;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioTokenRedefinicaoSenha implements PortaRepositorioTokenRedefinicaoSenha {

    private final RepositorioTokenRedefinicaoSenhaJpa jpaRepository;

    @Override
    public TokenRedefinicaoSenha save(TokenRedefinicaoSenha token) {
        return jpaRepository.save(token);
    }

    @Override
    public Optional<TokenRedefinicaoSenha> findByToken(String token) {
        return jpaRepository.findByToken(token);
    }

    @Override
    public List<TokenRedefinicaoSenha> findActiveByUserId(UUID userId) {
        return jpaRepository.findByUsuarioIdAndUsadoEmIsNull(userId);
    }
}
