package com.econference.autenticacao.aplicacao.servico;

import com.econference.autenticacao.aplicacao.excecao.EmailJaExisteExcecao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoRegistrarUsuario;
import com.econference.autenticacao.aplicacao.porta.saida.PortaEnvioEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenVerificacaoEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.aplicacao.porta.saida.PortaTokenConvite;
import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.TokenVerificacaoEmail;
import com.econference.autenticacao.dominio.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoRegistro implements CasoUsoRegistrarUsuario {

    private final PortaRepositorioUsuario userRepositoryPort;
    private final PortaRepositorioTokenVerificacaoEmail emailVerificationTokenRepositoryPort;
    private final PortaEnvioEmail emailSenderPort;
    private final PortaTokenConvite invitationTokenPort;
    private final PasswordEncoder passwordEncoder;
    private final ConfiguracaoEmail emailConfig;

    @Override
    @Transactional
    public ResultadoRegistro register(String firstName, String lastName, String email, String password,
                                      String phone, String invitationToken, String coOrganizerToken) {
        if (userRepositoryPort.existsByEmail(email)) {
            throw new EmailJaExisteExcecao(email);
        }

        Set<PapelUsuario> roles = new HashSet<>();
        roles.add(PapelUsuario.PARTICIPANT);

        boolean reviewerLinked = false;
        boolean coOrganizerLinked = false;

        if (invitationToken != null && !invitationToken.isBlank()) {
            reviewerLinked = invitationTokenPort.validateReviewerToken(invitationToken);
        }
        if (coOrganizerToken != null && !coOrganizerToken.isBlank()) {
            coOrganizerLinked = invitationTokenPort.validateCoOrganizerToken(coOrganizerToken);
        }

        Usuario user = Usuario.builder()
                .primeiroNome(firstName)
                .sobrenome(lastName)
                .email(email)
                .telefone(phone)
                .hashSenha(passwordEncoder.encode(password))
                .emailVerificado(false)
                .papeis(roles)
                .build();

        user = userRepositoryPort.save(user);

        String token = UUID.randomUUID().toString();
        TokenVerificacaoEmail verificationToken = TokenVerificacaoEmail.builder()
                .usuario(user)
                .token(token)
                .expiraEm(Instant.now().plus(emailConfig.getVerificationExpiryHours(), ChronoUnit.HOURS))
                .build();

        emailVerificationTokenRepositoryPort.save(verificationToken);
        emailSenderPort.sendVerificationEmail(email, firstName, token);

        return new ResultadoRegistro(user.getId(), reviewerLinked, coOrganizerLinked);
    }
}
