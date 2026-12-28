package com.econference.application;

import com.econference.EConferenceApplication;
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
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Período de inscrição via API (SPEC-API-08, 09; SPEC-TST-03). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PeriodoInscricaoIT {

    private static final String SENHA = "Senha@1234";
    private static final String CORPO_EVENTO = "{\"nome\":\"Congresso Periodo\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}";
    private static final String CORPO_CONFIGURACAO = "{\"nome\":\"Congresso Periodo\",\"titulo\":\"Congresso Periodo\","
            + "\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\","
            + "\"dataInicio\":\"2030-06-01T10:00:00Z\",\"dataTermino\":\"2030-06-02T10:00:00Z\"}";
    private static final String CORPO_PERIODO = "{\"inicio\":\"2030-01-10T00:00:00Z\",\"termino\":\"2030-05-20T00:00:00Z\","
            + "\"prorrogacao\":\"2030-05-25T00:00:00Z\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void rascunhoSubstituiPeriodoEGetDevolveEncerramentoEfetivo() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId).header("X-XSRF-TOKEN", csrf.token())
                        .cookie(csrf.cookie(), organizador).contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_CONFIGURACAO))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_PERIODO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encerramentoEfetivo").value(startsWith("2030-05-25T00:00:00")));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/periodo-inscricao").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.termino").value(startsWith("2030-05-20T00:00:00")));
    }

    @Test
    void publicadoSemPeriodoAceitaUmaGravacaoDepoisRecusa409() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId).header("X-XSRF-TOKEN", csrf.token())
                        .cookie(csrf.cookie(), organizador).contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_CONFIGURACAO))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO', publicado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        String corpoSemProrrogacao = "{\"inicio\":\"2030-01-10T00:00:00Z\",\"termino\":\"2030-05-20T00:00:00Z\"}";
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(corpoSemProrrogacao))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_PERIODO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));
    }

    @Test
    void terminoSemInicioRetornaPeriodoInvalidoComDetalhesPorCampo() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"termino\":\"2030-05-20T00:00:00Z\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"))
                .andExpect(jsonPath("$.detalhes.termino").exists());
    }

    @Test
    void prorrogacaoAdiaEmPublicadoEAntecipacaoRecebe409() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId).header("X-XSRF-TOKEN", csrf.token())
                        .cookie(csrf.cookie(), organizador).contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_CONFIGURACAO))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_PERIODO))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO', publicado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao/prorrogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prorrogacao\":\"2030-05-30T00:00:00Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encerramentoEfetivo").value(startsWith("2030-05-30T00:00:00")));
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao/prorrogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prorrogacao\":\"2030-05-22T00:00:00Z\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("PRORROGACAO_ANTECIPADA"));
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "periodo-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, 'ORGANIZADOR')",
                usuarioId);
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return resultado.getResponse().getCookie("auth_token");
    }

    private String criarEvento(Cookie jwt) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_EVENTO))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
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
