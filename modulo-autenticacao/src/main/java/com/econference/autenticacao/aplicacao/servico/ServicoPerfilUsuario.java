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
    public Usuario obterUsuarioPublico(UUID usuarioId) {
        return userRepositoryPort.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
    }

    @Override
    @Transactional
    public Usuario atualizarPerfil(UUID usuarioAutenticadoId, UUID usuarioAlvoId, String primeiroNome, String sobrenome, String telefone) {
        if (!usuarioAutenticadoId.equals(usuarioAlvoId)) {
            throw new AcessoNegadoExcecao("Você só pode atualizar o seu próprio perfil");
        }

        Usuario usuario = userRepositoryPort.findById(usuarioAlvoId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        if (primeiroNome != null) {
            usuario.setPrimeiroNome(primeiroNome);
        }
        if (sobrenome != null) {
            usuario.setSobrenome(sobrenome);
        }
        if (telefone != null) {
            usuario.setTelefone(telefone);
        }

        return userRepositoryPort.save(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<PapelUsuario> obterPapeis(UUID usuarioId) {
        Usuario usuario = userRepositoryPort.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        return usuario.getPapeis();
    }
}
