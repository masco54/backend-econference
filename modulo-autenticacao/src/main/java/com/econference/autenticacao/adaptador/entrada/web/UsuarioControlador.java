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

    private final CasoUsoObterUsuarioPublico getPublicUserUseCase;
    private final CasoUsoAtualizarPerfil updateProfileUseCase;
    private final CasoUsoObterMeusPapeis getMyRolesUseCase;

    @GetMapping("/eu/papeis")
    public ResponseEntity<RespostaPapeis> getMyRoles(@AuthenticationPrincipal PrincipalUsuarioAutenticado principal) {
        Set<PapelUsuario> roles = getMyRolesUseCase.getRoles(principal.getUserId());
        Set<String> roleNames = roles.stream()
                .map(role -> role.name().toLowerCase())
                .collect(Collectors.toSet());
        return ResponseEntity.ok(new RespostaPapeis(roleNames));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<RespostaUsuarioPublico> getUserById(@PathVariable UUID userId) {
        Usuario user = getPublicUserUseCase.getPublicUser(userId);
        return ResponseEntity.ok(MapeadorUsuario.toPublicUserResponse(user));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<RespostaUsuario> updateProfile(
            @AuthenticationPrincipal PrincipalUsuarioAutenticado principal,
            @PathVariable UUID userId,
            @Valid @RequestBody RequisicaoAtualizarPerfil request) {
        Usuario user = updateProfileUseCase.updateProfile(
                principal.getUserId(), userId,
                request.firstName(), request.lastName(), request.phone());
        return ResponseEntity.ok(MapeadorUsuario.toUserResponse(user));
    }
}
