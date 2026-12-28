package com.econference.autenticacao.adaptador.saida.identidade;

import com.econference.autenticacao.adaptador.saida.persistencia.RepositorioUsuarioJpa;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.utilitario.contrato.PortaContaConvidado;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdaptadorContaConvidado implements PortaContaConvidado {

    private final RepositorioUsuarioJpa repositorioUsuario;
    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean existeContaPorEmail(String email) {
        return repositorioUsuario.existsByEmailIgnoreCase(email);
    }

    @Override
    public UUID criarContaParticipante(String email, String primeiroNome, String sobrenome, String senha) {
        Usuario usuario = Usuario.builder()
                .email(email)
                .primeiroNome(primeiroNome)
                .sobrenome(sobrenome)
                .hashSenha(passwordEncoder.encode(senha))
                .emailVerificado(true)
                .papeis(new HashSet<>(Set.of(PapelUsuario.PARTICIPANTE)))
                .build();
        try {
            return repositorioUsuario.saveAndFlush(usuario).getId();
        } catch (DataIntegrityViolationException ex) {
            throw new ConflitoNegocioExcecao("EMAIL_JA_CADASTRADO", "Este e-mail já possui conta");
        }
    }
}
