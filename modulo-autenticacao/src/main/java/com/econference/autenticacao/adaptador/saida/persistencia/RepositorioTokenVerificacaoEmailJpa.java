package com.econference.autenticacao.adaptador.saida.persistencia;

import com.econference.autenticacao.dominio.TokenVerificacaoEmail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioTokenVerificacaoEmailJpa extends JpaRepository<TokenVerificacaoEmail, UUID> {

    Optional<TokenVerificacaoEmail> findByToken(String token);

    List<TokenVerificacaoEmail> findByUsuarioIdAndUsadoEmIsNull(UUID usuarioId);
}
