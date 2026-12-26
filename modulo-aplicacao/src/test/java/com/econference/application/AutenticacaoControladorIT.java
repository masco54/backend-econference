package com.econference.application;

import com.econference.EConferenceApplication;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(statements = "DELETE FROM autenticacao.sessoes_usuario", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class AutenticacaoControladorIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CorsConfigurationSource authCorsConfigurationSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.cors.allowed-origins}")
    private String configuredAllowedOrigins;

    // == US1: Login emite cookie HttpOnly ==

    @Test
    void login_withValidCredentials_setsHttpOnlyCookie() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@econference.local\",\"senha\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("auth_token"))
                .andExpect(cookie().httpOnly("auth_token", true))
                .andExpect(cookie().path("auth_token", "/"))
                .andExpect(jsonPath("$.email").value("admin@econference.local"))
                .andExpect(jsonPath("$.papeis").isArray());
    }

    @Test
    void login_withUnverifiedEmail_returns200WithCookie() throws Exception {
        String email = "nao-verificado-" + UUID.randomUUID() + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, FALSE)",
                UUID.randomUUID(), email, passwordEncoder.encode("Senha@1234"));
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"Senha@1234\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("auth_token"))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void login_withInvalidCredentials_returns401WithoutCookie() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@econference.local\",\"senha\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().doesNotExist("auth_token"));
    }

    // == US2: GET /autenticacao/eu autentica via cookie ==

    @Test
    void getMe_withValidCookie_returns200WithUserData() throws Exception {
        String jwt = obtainJwtCookie();
        mockMvc.perform(get("/api/v1/autenticacao/eu")
                        .cookie(new jakarta.servlet.http.Cookie("auth_token", jwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@econference.local"))
                .andExpect(jsonPath("$.papeis").isArray());
    }

    @Test
    void getMe_withoutCookie_returns401NaoAutenticado() throws Exception {
        mockMvc.perform(get("/api/v1/autenticacao/eu"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
    }

    // == US3: Logout remove o cookie ==

    @Test
    void logout_withValidCookie_returns204AndClearsCookie() throws Exception {
        String jwt = obtainJwtCookie();
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/sair")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .cookie(new jakarta.servlet.http.Cookie("auth_token", jwt)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("auth_token"))
                .andExpect(cookie().maxAge("auth_token", 0));
    }

    // == CSRF (SPEC-DEC-11, SPEC-TST-11) ==

    @Test
    void escritaSemTokenCsrf_retorna403CsrfInvalido() throws Exception {
        mockMvc.perform(post("/api/v1/autenticacao/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"primeiroNome\":\"Ana\",\"sobrenome\":\"Silva\",\"email\":\"ana-sem-csrf@econference.test\",\"senha\":\"Senha@1234\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));
    }

    @Test
    void csrf_devolveCabecalhoETokenEmCookie() throws Exception {
        mockMvc.perform(get("/api/v1/autenticacao/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cabecalho").value("X-XSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void duasEscritasAutenticadasComOMesmoToken_ambasTemSucesso() throws Exception {
        String email = "mesmo-token-" + UUID.randomUUID() + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                UUID.randomUUID(), email, passwordEncoder.encode("Senha@1234"));
        var csrf = obterCsrf();
        var login = mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"Senha@1234\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie jwt = login.getResponse().getCookie("auth_token");

        String[][] trocas = {{"Senha@1234", "Senha@5678"}, {"Senha@5678", "Senha@1234"}};
        for (String[] troca : trocas) {
            mockMvc.perform(post("/api/v1/autenticacao/senha/alterar")
                            .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"senhaAtual\":\"" + troca[0] + "\",\"novaSenha\":\"" + troca[1] + "\"}"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void escritaAutenticadaSemSessao_retorna401NaoAutenticado() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/senha/alterar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"Admin@123\",\"novaSenha\":\"Nova@12345\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
    }

    // == Erros em português (SPEC-DEC-10) ==

    @Test
    void registrar_comDadosInvalidos_retornaErroValidacaoComCamposEmDetalhes() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/registrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"primeiroNome\":\"A\",\"sobrenome\":\"Silva\",\"email\":\"invalido\",\"senha\":\"Senha@1234\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").isString())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.detalhes.primeiroNome").exists())
                .andExpect(jsonPath("$.detalhes.email").exists());
    }

    @Test
    void registrar_comEmailJaCadastrado_retorna409EmailJaCadastrado() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/registrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"primeiroNome\":\"Ana\",\"sobrenome\":\"Silva\",\"email\":\"admin@econference.local\",\"senha\":\"Senha@1234\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").isString())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_CADASTRADO"));
    }

    @Test
    void login_comCredenciaisInvalidas_retornaNaoAutenticado() throws Exception {
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@econference.local\",\"senha\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"))
                .andExpect(jsonPath("$.mensagem").isString());
    }

    // == US4: CORS configurado com allowCredentials ==

    @Test
    void corsConfig_allowsLocalhostWithCredentials() {
        var config = authCorsConfigurationSource.getCorsConfiguration(
                new org.springframework.mock.web.MockHttpServletRequest());
        assertThat(config).isNotNull();
        assertThat(config.getAllowCredentials()).isTrue();
        assertThat(config.getAllowedOrigins()).containsExactlyInAnyOrderElementsOf(
                java.util.Arrays.asList(configuredAllowedOrigins.split(",")));
        assertThat(config.getAllowedMethods()).contains("GET", "POST", "PUT", "DELETE");
        assertThat(config.getExposedHeaders()).contains("Retry-After");
    }

    @Test
    void cors_expoeRetryAfterNaRespostaReal() throws Exception {
        String origem = configuredAllowedOrigins.split(",")[0];
        mockMvc.perform(get("/api/v1/autenticacao/saude").header("Origin", origem))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Retry-After")));
    }

    // == SPEC-SEG-08: limites de tentativas por IP ==

    @Test
    void login_apos5FalhasNoMesmoIp_retorna429ComRetryAfter() throws Exception {
        String ip = ipUnico();
        for (int i = 0; i < 5; i++) {
            entrarComIp(ip, "admin@econference.local", "senha-errada", null).andExpect(status().isUnauthorized());
        }
        entrarComIp(ip, "admin@econference.local", "Admin@123", null)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.codigo").value("LIMITE_TENTATIVAS_EXCEDIDO"))
                .andExpect(cookie().doesNotExist("auth_token"));
    }

    @Test
    void login_bemSucedidoNaoContaParaOLimite() throws Exception {
        String ip = ipUnico();
        for (int i = 0; i < 4; i++) {
            entrarComIp(ip, "admin@econference.local", "senha-errada", null).andExpect(status().isUnauthorized());
        }
        entrarComIp(ip, "admin@econference.local", "Admin@123", null).andExpect(status().isOk());
        entrarComIp(ip, "admin@econference.local", "senha-errada", null).andExpect(status().isUnauthorized());
        entrarComIp(ip, "admin@econference.local", "Admin@123", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void login_xForwardedForNaoContornaOLimite() throws Exception {
        String ip = ipUnico();
        for (int i = 0; i < 5; i++) {
            entrarComIp(ip, "admin@econference.local", "senha-errada", "203.0.113." + i).andExpect(status().isUnauthorized());
        }
        entrarComIp(ip, "admin@econference.local", "senha-errada", "203.0.113.99").andExpect(status().isTooManyRequests());
    }

    @Test
    void loginsSimultaneosDoMesmoUsuario_ambosTemSucessoSemColidirSessao() throws Exception {
        String ip = ipUnico();
        entrarComIp(ip, "admin@econference.local", "Admin@123", null).andExpect(status().isOk());
        entrarComIp(ip, "admin@econference.local", "Admin@123", null).andExpect(status().isOk());
    }

    @Test
    void reenvioVerificacao_apos3ReenviosNoMesmoIp_retorna429() throws Exception {
        String ip = ipUnico();
        String email = "reenvio-" + UUID.randomUUID() + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, FALSE)",
                UUID.randomUUID(), email, passwordEncoder.encode("Senha@1234"));
        for (int i = 0; i < 3; i++) {
            reenviarComIp(ip, email).andExpect(status().isOk());
        }
        reenviarComIp(ip, email)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.codigo").value("LIMITE_TENTATIVAS_EXCEDIDO"));
    }

    private static int contadorIp = 0;

    private static String ipUnico() {
        contadorIp++;
        return "198.51.100." + contadorIp;
    }

    private org.springframework.test.web.servlet.ResultActions entrarComIp(
            String ip, String email, String senha, String xForwardedFor) throws Exception {
        var csrf = obterCsrf();
        var requisicao = post("/api/v1/autenticacao/entrar")
                .with(req -> {
                    req.setRemoteAddr(ip);
                    return req;
                })
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}");
        if (xForwardedFor != null) {
            requisicao.header("X-Forwarded-For", xForwardedFor);
        }
        return mockMvc.perform(requisicao);
    }

    private org.springframework.test.web.servlet.ResultActions reenviarComIp(String ip, String email) throws Exception {
        var csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/autenticacao/reenviar-verificacao")
                .with(req -> {
                    req.setRemoteAddr(ip);
                    return req;
                })
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"));
    }

    // == Helpers ==

    private record Csrf(String token, Cookie cookie) {}

    private Csrf obterCsrf() throws Exception {
        var result = mockMvc.perform(get("/api/v1/autenticacao/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        return new Csrf(token, result.getResponse().getCookie("XSRF-TOKEN"));
    }

    private String obtainJwtCookie() throws Exception {
        var csrf = obterCsrf();
        var result = mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@econference.local\",\"senha\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        var cookie = result.getResponse().getCookie("auth_token");
        if (cookie == null) throw new AssertionError("auth_token cookie not present after login");
        return cookie.getValue();
    }
}
