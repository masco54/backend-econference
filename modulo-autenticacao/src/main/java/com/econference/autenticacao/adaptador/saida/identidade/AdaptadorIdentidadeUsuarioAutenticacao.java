package com.econference.autenticacao.adaptador.saida.identidade;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdaptadorIdentidadeUsuarioAutenticacao implements PortaIdentidadeUsuario {

    private final PortaRepositorioUsuario userRepositoryPort;

    @Override
    public Optional<IdentidadeUsuario> findById(UUID userId) {
        return userRepositoryPort.findById(userId)
                .map(user -> new IdentidadeUsuario(
                        user.getId(),
                        user.getPrimeiroNome(),
                        user.getSobrenome(),
                        user.getEmail(),
                        user.isEmailVerificado(),
                        user.getPapeis().stream()
                                .map(PapelUsuario::name)
                                .collect(Collectors.toSet())
                ));
    }
}
