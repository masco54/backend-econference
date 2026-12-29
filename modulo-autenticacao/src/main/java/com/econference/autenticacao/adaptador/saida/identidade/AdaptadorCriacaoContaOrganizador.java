package com.econference.autenticacao.adaptador.saida.identidade;

import com.econference.autenticacao.aplicacao.evento.EmailVerificacaoSolicitado;
import com.econference.autenticacao.aplicacao.excecao.EmailJaExisteExcecao;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenVerificacaoEmail;
import com.econference.autenticacao.adaptador.saida.persistencia.RepositorioUsuarioJpa;
import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.TokenVerificacaoEmail;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.utilitario.contrato.PortaCriacaoContaOrganizador;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdaptadorCriacaoContaOrganizador implements PortaCriacaoContaOrganizador {

    private final RepositorioUsuarioJpa repositorioUsuario;
    private final PortaRepositorioTokenVerificacaoEmail repositorioToken;
    private final PasswordEncoder passwordEncoder;
    private final ConfiguracaoEmail configuracaoEmail;
    private final ApplicationEventPublisher publicador;

    @Override
    public ContaCriada criarContaOrganizador(String primeiroNome, String sobrenome, String email, String senha) {
        if (repositorioUsuario.existsByEmail(email)) {
            throw new EmailJaExisteExcecao(email);
        }

        Usuario usuario = Usuario.builder()
                .primeiroNome(primeiroNome)
                .sobrenome(sobrenome)
                .email(email)
                .hashSenha(passwordEncoder.encode(senha))
                .emailVerificado(false)
                .papeis(new HashSet<>(List.of(PapelUsuario.ORGANIZADOR, PapelUsuario.PARTICIPANTE)))
                .build();

        try {
            usuario = repositorioUsuario.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailJaExisteExcecao(email);
        }

        String token = UUID.randomUUID().toString();
        repositorioToken.save(TokenVerificacaoEmail.builder()
                .usuario(usuario)
                .token(token)
                .expiraEm(Instant.now().plus(configuracaoEmail.getVerificationExpiryHours(), ChronoUnit.HOURS))
                .build());
        publicador.publishEvent(new EmailVerificacaoSolicitado(email, token));

        Set<String> papeis = usuario.getPapeis().stream()
                .map(PapelUsuario::name)
                .collect(Collectors.toSet());
        return new ContaCriada(usuario.getId(), usuario.getPrimeiroNome(), usuario.getSobrenome(),
                usuario.getEmail(), usuario.isEmailVerificado(), papeis);
    }
}
