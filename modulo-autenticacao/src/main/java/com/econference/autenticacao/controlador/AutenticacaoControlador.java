package com.econference.autenticacao.controlador;

import com.econference.autenticacao.adaptador.entrada.web.dto.mapeador.MapeadorUsuario;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoAlterarSenha;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoEsqueciSenha;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoLogin;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoRedefinirSenha;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoRegistro;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoReenviarVerificacao;
import com.econference.autenticacao.adaptador.entrada.web.dto.requisicao.RequisicaoVerificarEmail;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaLogin;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaRegistro;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaUsuario;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoAlterarSenha;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoEsqueciSenha;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoLogin;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoLogout;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoObterUsuarioAtual;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoRedefinirSenha;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoRegistrarUsuario;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoReenviarVerificacao;
import com.econference.autenticacao.aplicacao.porta.entrada.CasoUsoVerificarEmail;
import com.econference.autenticacao.dominio.Usuario;
import com.econference.autenticacao.seguranca.PrincipalUsuarioAutenticado;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AutenticacaoControlador {

    private static final Logger log = LoggerFactory.getLogger(AutenticacaoControlador.class);

    private final CasoUsoRegistrarUsuario registerUserUseCase;
    private final CasoUsoVerificarEmail verifyEmailUseCase;
    private final CasoUsoReenviarVerificacao resendVerificationUseCase;
    private final CasoUsoLogin loginUseCase;
    private final CasoUsoLogout logoutUseCase;
    private final CasoUsoObterUsuarioAtual getCurrentUserUseCase;
    private final CasoUsoEsqueciSenha forgotPasswordUseCase;
    private final CasoUsoRedefinirSenha resetPasswordUseCase;
    private final CasoUsoAlterarSenha changePasswordUseCase;

    @Value("${app.jwt.expiration-days:7}")
    private int expirationDays;

    @GetMapping("/api/v1/autenticacao/saude")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("module", "autenticacao", "status", "up"));
    }

    @PostMapping("/api/v1/autenticacao/registrar")
    public ResponseEntity<RespostaRegistro> register(@Valid @RequestBody RequisicaoRegistro request) {
        log.info("Registro solicitado para email={}", request.email());
        var result = registerUserUseCase.registrar(
                request.firstName(), request.lastName(), request.email(),
                request.password(), request.phone(),
                request.invitationToken(), request.coOrganizerToken());

        log.info("Usuário registrado com sucesso userId={} email={}", result.usuarioId(), request.email());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RespostaRegistro(result.usuarioId(), result.revisorVinculado(), result.coorganizadorVinculado()));
    }

    /**
     * Verifica o e-mail via link clicado no e-mail (GET com ?token=).
     */
    @GetMapping("/api/v1/autenticacao/verificar-email")
    public ResponseEntity<Map<String, String>> verifyEmailGet(@RequestParam String token) {
        log.info("Verificação de email via GET token={}", token);
        MDC.put("emailToken", token.substring(0, Math.min(8, token.length())) + "…");
        verifyEmailUseCase.verificar(token);
        log.info("Email verificado com sucesso via GET");
        MDC.remove("emailToken");
        return ResponseEntity.ok(Map.of("message", "Email verificado com sucesso"));
    }

    /**
     * Verifica o e-mail via chamada JSON (POST com corpo { "token": "..." }).
     */
    @PostMapping("/api/v1/autenticacao/verificar-email")
    public ResponseEntity<Map<String, String>> verifyEmail(@Valid @RequestBody RequisicaoVerificarEmail request) {
        log.info("Verificação de email via POST");
        MDC.put("emailToken", request.token().substring(0, Math.min(8, request.token().length())) + "…");
        verifyEmailUseCase.verificar(request.token());
        log.info("Email verificado com sucesso via POST");
        MDC.remove("emailToken");
        return ResponseEntity.ok(Map.of("message", "Email verificado com sucesso"));
    }

    @PostMapping("/api/v1/autenticacao/reenviar-verificacao")
    public ResponseEntity<Map<String, String>> resendVerification(@Valid @RequestBody RequisicaoReenviarVerificacao request) {
        log.info("Reenvio de verificação solicitado para email={}", request.email());
        resendVerificationUseCase.reenviar(request.email());
        return ResponseEntity.ok(Map.of("message", "E-mail de verificação enviado"));
    }

    @PostMapping("/api/v1/autenticacao/entrar")
    public ResponseEntity<RespostaLogin> login(@Valid @RequestBody RequisicaoLogin request, HttpServletResponse response) {
        log.info("Tentativa de login email={}", request.email());
        var result = loginUseCase.entrar(request.email(), request.password());
        Usuario user = result.usuario();

        MDC.put("userId", user.getId().toString());
        MDC.put("userEmail", user.getEmail());
        log.info("Login efetuado com sucesso userId={}", user.getId());

        ResponseCookie cookie = ResponseCookie.from("auth_token", result.jwtBruto())
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .maxAge(Duration.ofDays(expirationDays))
                .path("/")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return ResponseEntity.ok(MapeadorUsuario.toLoginResponse(user));
    }

    @PostMapping("/api/v1/autenticacao/sair")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        log.info("Logout solicitado");
        String jwt = extractTokenFromCookie(request);
        if (jwt != null) {
            logoutUseCase.sair(jwt);
        }

        ResponseCookie cookie = ResponseCookie.from("auth_token", "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .maxAge(0)
                .path("/")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        log.info("Logout efetuado com sucesso");
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/autenticacao/eu")
    public ResponseEntity<RespostaUsuario> getCurrentUser(@AuthenticationPrincipal PrincipalUsuarioAutenticado principal) {
        log.debug("Buscando dados do usuário atual userId={}", principal.getUserId());
        Usuario user = getCurrentUserUseCase.obterUsuario(principal.getUserId());
        return ResponseEntity.ok(MapeadorUsuario.toUserResponse(user));
    }

    @PostMapping("/api/v1/autenticacao/senha/esquecida")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody RequisicaoEsqueciSenha request) {
        log.info("Solicitação de recuperação de senha email={}", request.email());
        forgotPasswordUseCase.esqueciSenha(request.email());
        return ResponseEntity.ok(Map.of("message", "Se o email existir, um link de redefinição foi enviado"));
    }

    @PostMapping("/api/v1/autenticacao/senha/redefinir")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody RequisicaoRedefinirSenha request) {
        log.info("Redefinição de senha via token");
        resetPasswordUseCase.redefinirSenha(request.token(), request.newPassword());
        log.info("Senha redefinida com sucesso");
        return ResponseEntity.ok(Map.of("message", "Senha redefinida com sucesso"));
    }

    @PostMapping("/api/v1/autenticacao/senha/alterar")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal PrincipalUsuarioAutenticado principal,
            @Valid @RequestBody RequisicaoAlterarSenha request) {
        log.info("Alteração de senha solicitada userId={}", principal.getUserId());
        changePasswordUseCase.alterarSenha(principal.getUserId(), request.currentPassword(), request.newPassword());
        log.info("Senha alterada com sucesso userId={}", principal.getUserId());
        return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso"));
    }

    private String extractTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if ("auth_token".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
