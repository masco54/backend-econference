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

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SPEC-TST-14: escrita atrasada não reverte um evento já ENCERRADO. Roda em PostgreSQL (perfil test).
 */
@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventoConcorrenciaIT {

    private static final String SENHA = "Senha@1234";
    private static final String CORPO_VALIDO = "{\"nome\":\"Congresso de Testes\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}";
    private static final String CORPO_ATUALIZACAO = "{\"nome\":\"Nome Atrasado\",\"titulo\":\"Nome Atrasado\",\"tipo\":\"WORKSHOP\","
            + "\"formato\":\"ONLINE\",\"tema\":\"Tema do evento\","
            + "\"dataInicio\":\"2030-06-01T10:00:00Z\",\"dataTermino\":\"2030-06-02T10:00:00Z\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void escritaAtrasadaNaoRevertePublicadoEncerrado() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);

        try (Connection encerramento = dataSource.getConnection()) {
            encerramento.setAutoCommit(false);
            try (PreparedStatement travar = encerramento.prepareStatement(
                    "SELECT id FROM evento.eventos WHERE id = ? FOR UPDATE")) {
                travar.setObject(1, UUID.fromString(eventoId));
                try (ResultSet ignorado = travar.executeQuery()) {
                    ignorado.next();
                }
            }
            try (PreparedStatement encerrar = encerramento.prepareStatement(
                    "UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?")) {
                encerrar.setObject(1, UUID.fromString(eventoId));
                encerrar.executeUpdate();
            }

            Csrf csrf = obterCsrf();
            CompletableFuture<Integer> atrasada = CompletableFuture.supplyAsync(() -> {
                try {
                    return mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                                    .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                                    .contentType(MediaType.APPLICATION_JSON).content(CORPO_ATUALIZACAO))
                            .andReturn().getResponse().getStatus();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });

            Thread.sleep(1500);
            assertThat(atrasada.isDone()).as("a escrita deve esperar o bloqueio").isFalse();

            encerramento.commit();

            assertThat(atrasada.get(30, java.util.concurrent.TimeUnit.SECONDS)).isEqualTo(409);
        }

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
        String nome = jdbcTemplate.queryForObject(
                "SELECT nome FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
        assertThat(status).isEqualTo("ENCERRADO");
        assertThat(nome).isEqualTo("Congresso de Testes");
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

    private Cookie usuarioComPapel(String papel) throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "concorrencia-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, ?)", usuarioId, papel);
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/autenticacao/entrar")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return resultado.getResponse().getCookie("auth_token");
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
