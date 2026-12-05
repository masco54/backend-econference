package com.econference.autenticacao.aplicacao.servico;

import com.econference.autenticacao.aplicacao.excecao.EmailNaoVerificadoExcecao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoLogin;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoLogout;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterUsuarioAtual;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioSessaoUsuario;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.SessaoUsuario;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.autenticacao.seguranca.FiltroAutenticacaoJwt;
import com.econference.autenticacao.seguranca.ServicoJwt;
import com.econference.utilitario.excecao.AutenticacaoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ServicoAutenticacao implements CasoUsoLogin, CasoUsoLogout, CasoUsoObterUsuarioAtual {

    private final PortaRepositorioUsuario userRepositoryPort;
    private final PortaRepositorioSessaoUsuario userSessionRepositoryPort;
    private final ServicoJwt jwtService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public ResultadoLogin entrar(String email, String senha) {
        Usuario user = userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new AutenticacaoExcecao("Credenciais inválidas"));

        if (!user.isEmailVerificado()) {
            throw new EmailNaoVerificadoExcecao();
        }

        if (!passwordEncoder.matches(senha, user.getHashSenha())) {
            throw new AutenticacaoExcecao("Credenciais inválidas");
        }

        Set<String> roleNames = user.getPapeis().stream()
                .map(PapelUsuario::name)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        String jwt = jwtService.generateToken(user.getId(), roleNames);

        SessaoUsuario session = SessaoUsuario.builder()
                .usuario(user)
                .hashToken(FiltroAutenticacaoJwt.hashToken(jwt))
                .expiraEm(jwtService.getExpiration(jwt))
                .build();

        userSessionRepositoryPort.save(session);

        return new ResultadoLogin(user, jwt);
    }

    @Override
    @Transactional
    public void sair(String jwtBruto) {
        String tokenHash = FiltroAutenticacaoJwt.hashToken(jwtBruto);
        userSessionRepositoryPort.findActiveByTokenHash(tokenHash)
                .ifPresent(session -> {
                    session.setInvalidadoEm(java.time.Instant.now());
                    userSessionRepositoryPort.save(session);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario obterUsuario(UUID usuarioId) {
        return userRepositoryPort.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", usuarioId));
    }
}
