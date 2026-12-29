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
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Páginas do site: endereço, ordem, PUT parcial e acesso (SPEC-API-21 a 25; SPEC-RN-20). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PaginaIT {

    private static final String SENHA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void geraEnderecoDoTituloComSufixoEReservadoEFallbackPagina() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        criar(eventoId, organizador, "{\"titulo\":\"Sobre nós\",\"conteudo\":\"<p>a</p>\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("RASCUNHO"))
                .andExpect(jsonPath("$.endereco").value("sobre-nos"))
                .andExpect(jsonPath("$.ordem").value(0));
        criar(eventoId, organizador, "{\"titulo\":\"Sobre nós\",\"conteudo\":\"<p>b</p>\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endereco").value("sobre-nos-2"))
                .andExpect(jsonPath("$.ordem").value(1));
        criar(eventoId, organizador, "{\"titulo\":\"Noticias\",\"conteudo\":\"<p>c</p>\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endereco").value("noticias-2"));
        criar(eventoId, organizador, "{\"titulo\":\"!!!\",\"conteudo\":\"<p>d</p>\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endereco").value("pagina"));
    }

    @Test
    void enderecoInformadoEhNormalizadoEValidado() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        criar(eventoId, organizador, "{\"titulo\":\"A\",\"conteudo\":\"<p>a</p>\",\"endereco\":\"  Quem-Somos  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endereco").value("quem-somos"));
        criar(eventoId, organizador, "{\"titulo\":\"B\",\"conteudo\":\"<p>b</p>\",\"endereco\":\"quem-somos\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_PAGINA_EM_USO"));
        criar(eventoId, organizador, "{\"titulo\":\"C\",\"conteudo\":\"<p>c</p>\",\"endereco\":\"inscricao\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_PAGINA_RESERVADO"));
        criar(eventoId, organizador, "{\"titulo\":\"D\",\"conteudo\":\"<p>d</p>\",\"endereco\":\"a--b\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
        criar(eventoId, organizador, "{\"titulo\":\"E\",\"conteudo\":\"<p>e</p>\",\"endereco\":\"\"}")
                .andExpect(status().isBadRequest());
        criar(eventoId, organizador, "{\"titulo\":\"F\",\"conteudo\":\"<p>f</p>\",\"ordem\":-1}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void putSemEnderecoOrdemOuCapaMantemValoresEListaPorOrdem() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String primeiraId = criarPagina(eventoId, organizador,
                "{\"titulo\":\"Primeira\",\"conteudo\":\"<p>1</p>\",\"endereco\":\"primeira\",\"ordem\":5}");
        String segundaId = criarPagina(eventoId, organizador,
                "{\"titulo\":\"Segunda\",\"conteudo\":\"<p>2</p>\",\"ordem\":0}");

        atualizar(eventoId, primeiraId, organizador,
                "{\"titulo\":\"Primeira editada\",\"conteudo\":\"<p>x</p>\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Primeira editada"))
                .andExpect(jsonPath("$.endereco").value("primeira"))
                .andExpect(jsonPath("$.ordem").value(5));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/paginas").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(segundaId))
                .andExpect(jsonPath("$[1].id").value(primeiraId));
    }

    @Test
    void recusaEnderecoDeOutraPaginaMasAceitaProprio() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        criarPagina(eventoId, organizador, "{\"titulo\":\"Um\",\"conteudo\":\"<p>1</p>\",\"endereco\":\"um\"}");
        String doisId = criarPagina(eventoId, organizador,
                "{\"titulo\":\"Dois\",\"conteudo\":\"<p>2</p>\",\"endereco\":\"dois\"}");

        atualizar(eventoId, doisId, organizador,
                "{\"titulo\":\"Dois\",\"conteudo\":\"<p>2</p>\",\"endereco\":\"um\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_PAGINA_EM_USO"));
        atualizar(eventoId, doisId, organizador,
                "{\"titulo\":\"Dois\",\"conteudo\":\"<p>2</p>\",\"endereco\":\"dois\"}")
                .andExpect(status().isOk());
    }

    @Test
    void obtemExcluiENaoMembroRecebeNaoEncontrado() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String paginaId = criarPagina(eventoId, organizador,
                "{\"titulo\":\"Sobre\",\"conteudo\":\"<p>x</p>\"}");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/paginas/" + paginaId).cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo").value("<p>x</p>"));

        Csrf csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + eventoId + "/paginas/" + paginaId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/paginas/" + paginaId).cookie(organizador))
                .andExpect(status().isNotFound());

        Cookie outro = organizador();
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/paginas").cookie(outro))
                .andExpect(status().isNotFound());
        criar(eventoId, outro, "{\"titulo\":\"Alheia\",\"conteudo\":\"<p>x</p>\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void publicaDespublicaEOrdenaExigindoTodosOsIds() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String umId = criarPagina(eventoId, organizador, "{\"titulo\":\"Um\",\"conteudo\":\"<p>1</p>\"}");
        String doisId = criarPagina(eventoId, organizador, "{\"titulo\":\"Dois\",\"conteudo\":\"<p>2</p>\"}");

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas/" + umId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("PUBLICADA"));
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas/" + umId + "/despublicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("RASCUNHO"));

        Csrf csrfOrdem = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/paginas/ordem")
                        .header("X-XSRF-TOKEN", csrfOrdem.token()).cookie(csrfOrdem.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paginaIds\":[\"" + umId + "\"]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/paginas/ordem")
                        .header("X-XSRF-TOKEN", csrfOrdem.token()).cookie(csrfOrdem.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paginaIds\":[\"" + umId + "\",\"" + umId + "\"]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/paginas/ordem")
                        .header("X-XSRF-TOKEN", csrfOrdem.token()).cookie(csrfOrdem.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paginaIds\":[\"" + doisId + "\",\"" + umId + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(doisId))
                .andExpect(jsonPath("$[1].id").value(umId));
    }

    private String criarPagina(String eventoId, Cookie organizador, String corpo) throws Exception {
        return JsonPath.read(criar(eventoId, organizador, corpo)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions criar(String eventoId, Cookie organizador, String corpo) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions atualizar(String eventoId, String paginaId, Cookie organizador, String corpo)
            throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/paginas/" + paginaId)
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "pagina-" + usuarioId + "@econference.test";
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
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Pagina\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private Csrf obterCsrf() throws Exception {
        var result = mockMvc.perform(get("/api/v1/autenticacao/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        assertThat(token).isNotBlank();
        return new Csrf(token, result.getResponse().getCookie("XSRF-TOKEN"));
    }

    private record Csrf(String token, Cookie cookie) {}
}
