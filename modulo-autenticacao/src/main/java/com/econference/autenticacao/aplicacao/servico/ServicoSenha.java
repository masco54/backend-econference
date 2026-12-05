package com.econference.autenticacao.aplicacao.servico;

import com.econference.autenticacao.aplicacao.excecao.TokenInvalidoExcecao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoAlterarSenha;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoEsqueciSenha;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoRedefinirSenha;
import com.econference.autenticacao.aplicacao.porta.saida.PortaEnvioEmail;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioTokenRedefinicaoSenha;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioSessaoUsuario;
import com.econference.autenticacao.configuracao.ConfiguracaoEmail;
import com.econference.autenticacao.dominio.TokenRedefinicaoSenha;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.utilitario.excecao.AutenticacaoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoSenha implements CasoUsoEsqueciSenha, CasoUsoRedefinirSenha, CasoUsoAlterarSenha {

    private final PortaRepositorioUsuario userRepositoryPort;
    private final PortaRepositorioTokenRedefinicaoSenha tokenRepositoryPort;
    private final PortaRepositorioSessaoUsuario userSessionRepositoryPort;
    private final PortaEnvioEmail emailSenderPort;
    private final PasswordEncoder passwordEncoder;
    private final ConfiguracaoEmail emailConfig;

    @Override
    @Transactional
    public void forgotPassword(String email) {
        // Sempre retorna sucesso para evitar enumeração de contas
        userRepositoryPort.findByEmail(email).ifPresent(user -> {
            // Invalida tokens ativos existentes
            tokenRepositoryPort.findActiveByUserId(user.getId())
                    .forEach(t -> {
                        t.setUsadoEm(Instant.now());
                        tokenRepositoryPort.save(t);
                    });

            String token = UUID.randomUUID().toString();
            TokenRedefinicaoSenha resetToken = TokenRedefinicaoSenha.builder()
                    .usuario(user)
                    .token(token)
                    .expiraEm(Instant.now().plus(emailConfig.getResetTokenExpiryHours(), ChronoUnit.HOURS))
                    .build();

            tokenRepositoryPort.save(resetToken);
            emailSenderPort.sendPasswordResetEmail(user.getEmail(), user.getPrimeiroNome(), token);
        });
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        TokenRedefinicaoSenha resetToken = tokenRepositoryPort.findByToken(token)
                .orElseThrow(() -> new TokenInvalidoExcecao("Token de redefinição inválido"));

        if (resetToken.isUsed()) {
            throw new TokenInvalidoExcecao("Token de redefinição já utilizado");
        }
        if (resetToken.isExpired()) {
            throw new TokenInvalidoExcecao("Token de redefinição expirado");
        }

        resetToken.setUsadoEm(Instant.now());
        tokenRepositoryPort.save(resetToken);

        Usuario user = resetToken.getUsuario();
        user.setHashSenha(passwordEncoder.encode(newPassword));
        userRepositoryPort.save(user);

        // Invalida todas as sessões ativas deste usuário
        userSessionRepositoryPort.invalidateAllByUserId(user.getId());
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        Usuario user = userRepositoryPort.findById(userId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", userId));

        if (!passwordEncoder.matches(currentPassword, user.getHashSenha())) {
            throw new AutenticacaoExcecao("Senha atual incorreta");
        }

        user.setHashSenha(passwordEncoder.encode(newPassword));
        userRepositoryPort.save(user);
    }
}
