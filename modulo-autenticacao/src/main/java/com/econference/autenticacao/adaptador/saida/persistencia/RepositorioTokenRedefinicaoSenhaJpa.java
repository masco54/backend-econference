package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.dominio.TokenRedefinicaoSenha;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioTokenRedefinicaoSenhaJpa extends JpaRepository<TokenRedefinicaoSenha, UUID> {

    Optional<TokenRedefinicaoSenha> findByToken(String token);

    List<TokenRedefinicaoSenha> findByUsuarioIdAndUsadoEmIsNull(UUID usuarioId);
}
