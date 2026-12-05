package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenVerificacaoEmail;
import com.econference.autenticacao.dominio.TokenVerificacaoEmail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorRepositorioTokenVerificacaoEmail implements PortaRepositorioTokenVerificacaoEmail {

    private final RepositorioTokenVerificacaoEmailJpa jpaRepository;

    @Override
    public TokenVerificacaoEmail save(TokenVerificacaoEmail token) {
        return jpaRepository.save(token);
    }

    @Override
    public Optional<TokenVerificacaoEmail> findByToken(String token) {
        return jpaRepository.findByToken(token);
    }

    @Override
    public List<TokenVerificacaoEmail> findActiveByUserId(UUID userId) {
        return jpaRepository.findByUsuarioIdAndUsadoEmIsNull(userId);
    }
}
