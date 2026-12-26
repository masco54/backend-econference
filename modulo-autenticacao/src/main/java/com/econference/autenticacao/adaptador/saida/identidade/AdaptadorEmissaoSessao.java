package com.econference.autenticacao.adaptador.saida.identidade;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioSessaoUsuario;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.SessaoUsuario;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.autenticacao.seguranca.FiltroAutenticacaoJwt;
import com.econference.autenticacao.seguranca.ServicoJwt;
import com.econference.utilitario.contrato.PortaEmissaoSessao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdaptadorEmissaoSessao implements PortaEmissaoSessao {

    private final PortaRepositorioUsuario repositorioUsuario;
    private final PortaRepositorioSessaoUsuario repositorioSessao;
    private final ServicoJwt jwtService;

    @Value("${app.jwt.expiration-days:7}")
    private int expirationDays;

    @Override
    public ResponseCookie emitirSessao(UUID usuarioId) {
        Usuario usuario = repositorioUsuario.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário", usuarioId));

        Set<String> papeis = usuario.getPapeis().stream()
                .map(PapelUsuario::name)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        String jwt = jwtService.generateToken(usuario.getId(), papeis);

        repositorioSessao.save(SessaoUsuario.builder()
                .usuario(usuario)
                .hashToken(FiltroAutenticacaoJwt.hashToken(jwt))
                .expiraEm(jwtService.getExpiration(jwt))
                .build());

        return ResponseCookie.from("auth_token", jwt)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .maxAge(Duration.ofDays(expirationDays))
                .path("/")
                .build();
    }
}
