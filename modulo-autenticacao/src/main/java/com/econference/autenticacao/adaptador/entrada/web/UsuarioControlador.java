package com.econference.autenticacao.adaptador.entrada.web;

import com.econference.autenticacao.adaptador.entrada.web.dto.mapeador.MapeadorUsuario;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoAtualizarPerfil;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaPapeis;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaUsuario;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaUsuarioPublico;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoAtualizarPerfil;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterMeusPapeis;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterUsuarioPublico;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.autenticacao.seguranca.PrincipalUsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioControlador {

    private final CasoUsoObterUsuarioPublico casoUsoObterUsuarioPublico;
    private final CasoUsoAtualizarPerfil casoUsoAtualizarPerfil;
    private final CasoUsoObterMeusPapeis casoUsoObterMeusPapeis;

    @GetMapping("/eu/papeis")
    public ResponseEntity<RespostaPapeis> obterMeusPapeis(@AuthenticationPrincipal PrincipalUsuarioAutenticado principal) {
        Set<PapelUsuario> papeis = casoUsoObterMeusPapeis.obterPapeis(principal.getUserId());
        Set<String> nomesPapeis = papeis.stream()
                .map(papel -> papel.name().toLowerCase())
                .collect(Collectors.toSet());
        return ResponseEntity.ok(new RespostaPapeis(nomesPapeis));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<RespostaUsuarioPublico> obterUsuarioPorId(@PathVariable UUID userId) {
        Usuario usuario = casoUsoObterUsuarioPublico.obterUsuarioPublico(userId);
        return ResponseEntity.ok(MapeadorUsuario.toPublicUserResponse(usuario));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<RespostaUsuario> atualizarPerfil(
            @AuthenticationPrincipal PrincipalUsuarioAutenticado principal,
            @PathVariable UUID userId,
            @Valid @RequestBody RequisicaoAtualizarPerfil requisicao) {
        Usuario usuario = casoUsoAtualizarPerfil.atualizarPerfil(
                principal.getUserId(), userId,
                requisicao.firstName(), requisicao.lastName(), requisicao.phone());
        return ResponseEntity.ok(MapeadorUsuario.toUserResponse(usuario));
    }
}
