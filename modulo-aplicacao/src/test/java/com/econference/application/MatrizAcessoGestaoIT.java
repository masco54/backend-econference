package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatrizAcessoGestaoIT {

    @MockitoBean
    private PortaNotificacaoEmail portaNotificacaoEmail;

    private static final String SENHA = "Senha@1234";
    private static final String CORPO_VALIDO = "{\"nome\":\"Congresso de Testes\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}";
    private static final String CORPO_CONFIGURACAO = "{\"nome\":\"Congresso Matriz\",\"titulo\":\"Congresso Matriz\",\"tipo\":\"WORKSHOP\","
            + "\"formato\":\"ONLINE\",\"tema\":\"Tema do evento\","
            + "\"dataInicio\":\"2030-06-01T10:00:00Z\",\"dataTermino\":\"2030-06-02T10:00:00Z\"}";
    private static final String NAO_ENCONTRADO = "NAO_ENCONTRADO";
    private static final String ACESSO_NEGADO = "ACESSO_NEGADO";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void rotasDeOrganizador_principalEConvidadoAceito_acessam_demaisAtoresRecebem404() throws Exception {
        Cenario c = cenario();
        String base = "/api/v1/eventos/" + c.eventoId;

        for (Ator ator : Ator.values()) {
            boolean acesso = ator == Ator.PRINCIPAL || ator == Ator.CONVIDADO;
            Cookie cookie = c.cookies.get(ator);
            esperar(cookie, get(base), null, acesso ? 200 : 404, acesso ? null : NAO_ENCONTRADO);
            esperar(cookie, get(base + "/checklist"), null, acesso ? 200 : 404, acesso ? null : NAO_ENCONTRADO);
            esperar(cookie, put(base), CORPO_CONFIGURACAO, acesso ? 200 : 404, acesso ? null : NAO_ENCONTRADO);
        }
    }

    @Test
    void rotaDeEquipe_somentePrincipal_convidadoRecebe403_demaisRecebem404() throws Exception {
        Cenario c = cenario();
        String url = "/api/v1/eventos/" + c.eventoId + "/equipe";

        esperar(c.cookies.get(Ator.PRINCIPAL), get(url), null, 200, null);
        esperar(c.cookies.get(Ator.CONVIDADO), get(url), null, 403, ACESSO_NEGADO);
        esperar(c.cookies.get(Ator.REVOGADO), get(url), null, 404, NAO_ENCONTRADO);
        esperar(c.cookies.get(Ator.ESTRANHO), get(url), null, 404, NAO_ENCONTRADO);
        esperar(c.cookies.get(Ator.ADMIN), get(url), null, 404, NAO_ENCONTRADO);
    }

    @Test
    void rotasAdministrativas_somenteAdmin_demaisAtoresRecebem403() throws Exception {
        Cenario c = cenario();
        String rascunhos = "/api/v1/eventos/administracao/rascunhos-vencidos";
        String evento = "/api/v1/eventos/" + c.eventoId;

        for (Ator ator : Ator.values()) {
            Cookie cookie = c.cookies.get(ator);
            if (ator == Ator.ADMIN) {
                esperar(cookie, get(rascunhos), null, 200, null);
            } else {
                esperar(cookie, get(rascunhos), null, 403, ACESSO_NEGADO);
                esperar(cookie, delete(evento), null, 403, ACESSO_NEGADO);
            }
        }
    }

    @Test
    void escritaSemCsrf_retorna403() throws Exception {
        Cenario c = cenario();
        mockMvc.perform(put("/api/v1/eventos/" + c.eventoId)
                        .cookie(c.cookies.get(Ator.PRINCIPAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_CONFIGURACAO))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/convites/ativacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"x\",\"primeiroNome\":\"Ana\",\"sobrenome\":\"Silva\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isForbidden());
    }

    private enum Ator { PRINCIPAL, CONVIDADO, REVOGADO, ESTRANHO, ADMIN }

    private record Cenario(String eventoId, Map<Ator, Cookie> cookies) {}

    private Cenario cenario() throws Exception {
        Cookie principal = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(principal);

        UUID convidadoId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, convidadoId, "ACEITO");
        UUID revogadoId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, revogadoId, "REVOGADO");

        Map<Ator, Cookie> cookies = new EnumMap<>(Ator.class);
        cookies.put(Ator.PRINCIPAL, principal);
        cookies.put(Ator.CONVIDADO, entrar(emailDo(convidadoId)));
        cookies.put(Ator.REVOGADO, entrar(emailDo(revogadoId)));
        cookies.put(Ator.ESTRANHO, usuarioComPapel("ORGANIZADOR"));
        cookies.put(Ator.ADMIN, usuarioComPapel("ADMINISTRADOR"));
        return new Cenario(eventoId, cookies);
    }

    private void esperar(Cookie cookie, MockHttpServletRequestBuilder requisicao, String corpo,
                         int statusEsperado, String codigoEsperado) throws Exception {
        Csrf csrf = obterCsrf();
        MockHttpServletRequestBuilder builder = requisicao.cookie(cookie, csrf.cookie())
                .header("X-XSRF-TOKEN", csrf.token());
        if (corpo != null) {
            builder = builder.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        var acao = mockMvc.perform(builder).andExpect(status().is(statusEsperado));
        if (codigoEsperado != null) {
            acao.andExpect(jsonPath("$.codigo").value(codigoEsperado));
        }
    }

    private UUID criarUsuario(String papel) {
        UUID usuarioId = UUID.randomUUID();
        String email = "matriz-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update(
                "INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, ?)", usuarioId, papel);
        return usuarioId;
    }

    private Cookie usuarioComPapel(String papel) throws Exception {
        return entrar(emailDo(criarUsuario(papel)));
    }

    private void semearConvite(String eventoId, UUID usuarioId, String situacao) {
        String hash = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.update(
                "INSERT INTO evento.convites_organizador (id, evento_id, email, usuario_id, situacao, hash_token, "
                        + "convidado_em, enviado_em, expira_em, aceito_em) "
                        + "VALUES (?, ?, ?, ?, ?, ?, now(), now(), now() + interval '7 days', "
                        + "CASE WHEN ? = 'ACEITO' THEN now() ELSE NULL END)",
                UUID.randomUUID(), UUID.fromString(eventoId), emailDo(usuarioId), usuarioId, situacao, hash, situacao);
    }

    private String emailDo(UUID usuarioId) {
        return jdbcTemplate.queryForObject(
                "SELECT email FROM autenticacao.usuarios WHERE id = ?", String.class, usuarioId);
    }

    private String criarEvento(Cookie jwt) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_VALIDO))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private Cookie entrar(String email) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie jwt = resultado.getResponse().getCookie("auth_token");
        if (jwt == null) {
            throw new AssertionError("auth_token cookie not present after login");
        }
        return jwt;
    }

    private record Csrf(String token, Cookie cookie) {}

    private Csrf obterCsrf() throws Exception {
        var result = mockMvc.perform(get("/api/v1/autenticacao/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        return new Csrf(token, result.getResponse().getCookie("XSRF-TOKEN"));
    }
}
