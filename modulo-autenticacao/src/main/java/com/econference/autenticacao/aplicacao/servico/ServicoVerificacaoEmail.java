package com.econference.autenticacao.aplicacao.servico;

import com.econference.autenticacao.aplicacao.excecao.TokenInvalidoExcecao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoReenviarVerificacao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoVerificarEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaEnvioEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenVerificacaoEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.autenticacao.dominio.TokenVerificacaoEmail;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoVerificacaoEmail implements CasoUsoVerificarEmail, CasoUsoReenviarVerificacao {

    private final PortaRepositorioTokenVerificacaoEmail tokenRepositoryPort;
    private final PortaRepositorioUsuario userRepositoryPort;
    private final PortaEnvioEmail emailSenderPort;
    private final ConfiguracaoEmail emailConfig;

    @Override
    @Transactional
    public void verificar(String token) {
        TokenVerificacaoEmail verificationToken = tokenRepositoryPort.findByToken(token)
                .orElseThrow(() -> new TokenInvalidoExcecao("Token de verificação inválido"));

        if (verificationToken.isUsed()) {
            throw new TokenInvalidoExcecao("Token de verificação já utilizado");
        }
        if (verificationToken.isExpired()) {
            throw new TokenInvalidoExcecao("Token de verificação expirado");
        }

        verificationToken.setUsadoEm(Instant.now());
        tokenRepositoryPort.save(verificationToken);

        Usuario user = verificationToken.getUsuario();
        user.setEmailVerificado(true);
        userRepositoryPort.save(user);
    }

    @Override
    @Transactional
    public void reenviar(String email) {
        Usuario user = userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", email));

        // Invalida tokens ativos existentes
        tokenRepositoryPort.findActiveByUserId(user.getId())
                .forEach(t -> {
                    t.setUsadoEm(Instant.now());
                    tokenRepositoryPort.save(t);
                });

        String newToken = UUID.randomUUID().toString();
        TokenVerificacaoEmail verificationToken = TokenVerificacaoEmail.builder()
                .usuario(user)
                .token(newToken)
                .expiraEm(Instant.now().plus(emailConfig.getVerificationExpiryHours(), ChronoUnit.HOURS))
                .build();

        tokenRepositoryPort.save(verificationToken);
        emailSenderPort.sendVerificationEmail(user.getEmail(), user.getPrimeiroNome(), newToken);
    }
}
