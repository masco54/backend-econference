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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcessoEquipeEventoIT {

    private static final String SENHA = "Senha@1234";
    private static final String CORPO_VALIDO = "{\"nome\":\"Congresso de Testes\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}";
    private static final String CORPO_CONFIGURACAO = "{\"nome\":\"Congresso Equipe\",\"titulo\":\"Congresso Equipe\",\"tipo\":\"WORKSHOP\","
            + "\"formato\":\"ONLINE\",\"tema\":\"Tema do evento\","
            + "\"dataInicio\":\"2030-06-01T10:00:00Z\",\"dataTermino\":\"2030-06-02T10:00:00Z\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void convidadoAceito_acessaConfiguracaoEChecklist_masNaoPublicaNemEncerra() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado))
                .andExpect(status().isOk());
        Csrf csrf = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), convidado)
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_CONFIGURACAO))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/modalidades").cookie(convidado))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/checklist").cookie(convidado))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), convidado))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/encerramento")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), convidado))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void convitePendenteOuRevogado_ouEstranho_recebe404() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);

        UUID pendenteId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, pendenteId, "PENDENTE");
        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(entrar(emailDo(pendenteId))))
                .andExpect(status().isNotFound());

        Cookie estranho = usuarioComPapel("ORGANIZADOR");
        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(estranho))
                .andExpect(status().isNotFound());
    }

    @Test
    void revogacao_valeNaRequisicaoSeguinteComOMesmoCookie() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");
        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado))
                .andExpect(status().isOk());

        jdbcTemplate.update("UPDATE evento.convites_organizador SET situacao = 'REVOGADO', revogado_em = now() "
                + "WHERE evento_id = ? AND usuario_id = ?", UUID.fromString(eventoId), convidadoId);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado))
                .andExpect(status().isNotFound());
    }

    @Test
    void meusEventos_incluiConviteAceitoComoConvidado_eOcultaPendenteERevogado() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoAceito = criarEvento(organizador);
        String eventoPendente = criarEvento(organizador);
        String eventoRevogado = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoAceito, convidadoId, "ACEITO");
        semearConvite(eventoPendente, convidadoId, "PENDENTE");
        semearConvite(eventoRevogado, convidadoId, "REVOGADO");

        mockMvc.perform(get("/api/v1/eventos").cookie(convidado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(eventoAceito))
                .andExpect(jsonPath("$.itens[0].papelNoEvento").value("CONVIDADO"));

        mockMvc.perform(get("/api/v1/eventos").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(3))
                .andExpect(jsonPath("$.itens[0].papelNoEvento").value("PRINCIPAL"));
    }

    @Test
    void administrador_naoGanhaAcessoAoEventoDeOutroOrganizador() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(administrador))
                .andExpect(status().isNotFound());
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

    private Cookie usuarioComPapel(String papel) throws Exception {
        return entrar(emailDo(criarUsuario(papel)));
    }

    private UUID criarUsuario(String papel) {
        UUID usuarioId = UUID.randomUUID();
        String email = "equipe-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update(
                "INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, ?)", usuarioId, papel);
        return usuarioId;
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
