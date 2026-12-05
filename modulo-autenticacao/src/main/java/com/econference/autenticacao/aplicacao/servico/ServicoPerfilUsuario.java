package com.econference.autenticacao.aplicacao.servico;

import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoAtualizarPerfil;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterMeusPapeis;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterUsuarioPublico;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.utilitario.excecao.AcessoNegadoExcecao;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoPerfilUsuario implements CasoUsoObterUsuarioPublico, CasoUsoAtualizarPerfil, CasoUsoObterMeusPapeis {

    private final PortaRepositorioUsuario userRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public Usuario getPublicUser(UUID userId) {
        return userRepositoryPort.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
    }

    @Override
    @Transactional
    public Usuario updateProfile(UUID authenticatedUserId, UUID targetUserId, String firstName, String lastName, String phone) {
        if (!authenticatedUserId.equals(targetUserId)) {
            throw new AcessoNegadoExcecao("Você só pode atualizar o seu próprio perfil");
        }

        Usuario user = userRepositoryPort.findById(targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        if (firstName != null) {
            user.setPrimeiroNome(firstName);
        }
        if (lastName != null) {
            user.setSobrenome(lastName);
        }
        if (phone != null) {
            user.setTelefone(phone);
        }

        return userRepositoryPort.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<PapelUsuario> getRoles(UUID userId) {
        Usuario user = userRepositoryPort.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        return user.getPapeis();
    }
}
