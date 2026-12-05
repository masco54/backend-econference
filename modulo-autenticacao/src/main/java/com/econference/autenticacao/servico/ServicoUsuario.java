package com.econference.autenticacao.servico;

import com.econference.autenticacao.dominio.Usuario;
import com.econference.autenticacao.repositorio.RepositorioUsuario;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServicoUsuario {

    private final RepositorioUsuario userRepository;

    public Usuario findById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", id));
    }

    public Usuario findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", email));
    }
}
