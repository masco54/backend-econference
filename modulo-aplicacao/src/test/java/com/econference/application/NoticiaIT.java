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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Notícias do site: CRUD por organizador, sanitização, limites e isolamento por evento (SPEC-API-14 a 18; SPEC-RN-19). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class NoticiaIT {

    private static final String SENHA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void criaComTituloEConteudoEmRascunhoSanitizado() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        ResultActions criada = criar(eventoId, organizador, "Abertura",
                "<p onclick=\"x()\">Oi</p><script>alert(1)</script>")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("RASCUNHO"))
                .andExpect(jsonPath("$.publicadaEm").doesNotExist())
                .andExpect(jsonPath("$.conteudo").value("<p>Oi</p>"));
        String noticiaId = JsonPath.read(criada.andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/noticias/" + noticiaId)
                        .cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Abertura"));
    }

    @Test
    void recusaConteudoVazioAposSanitizarEAcimaDeCemMil() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        criar(eventoId, organizador, "Vazia", "<script>x()</script>")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
        criar(eventoId, organizador, "Longa", "a".repeat(100_001))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void capaDeOutroEventoEhRecusadaEPutSemCapaMantemAAtual() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String outroEventoId = criarEvento(organizador);
        String capaDoEvento = enviarImagem(eventoId, organizador);
        String capaDeOutro = enviarImagem(outroEventoId, organizador);

        criar(eventoId, organizador, "Com capa alheia", "<p>x</p>", capaDeOutro)
                .andExpect(status().isBadRequest());

        String noticiaId = JsonPath.read(criar(eventoId, organizador, "Com capa", "<p>x</p>", capaDoEvento)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        atualizar(eventoId, noticiaId, organizador, "Editada", "<p>y</p>", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capaImagemId").value(capaDoEvento))
                .andExpect(jsonPath("$.capaImagemUrl").value("/api/v1/imagens/" + capaDoEvento));
    }

    @Test
    void listaPorCriacaoDescEExcluiComNoContent() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        criar(eventoId, organizador, "Primeira", "<p>1</p>").andExpect(status().isCreated());
        String segundaId = JsonPath.read(criar(eventoId, organizador, "Segunda", "<p>2</p>")
                .andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/noticias").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens[0].titulo").value("Segunda"));

        Csrf csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + eventoId + "/noticias/" + segundaId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isNoContent());
    }

    @Test
    void naoMembroRecebeNaoEncontradoEmTodasAsOperacoes() throws Exception {
        String eventoId = criarEvento(organizador());
        Cookie outro = organizador();

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/noticias").cookie(outro))
                .andExpect(status().isNotFound());
        criar(eventoId, outro, "Alheia", "<p>x</p>").andExpect(status().isNotFound());
    }

    @Test
    void publicarEDespublicarSaoIdempotentesEMantemPrimeiraPublicacao() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String noticiaId = JsonPath.read(criar(eventoId, organizador, "Pub", "<p>x</p>")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        Instant publicadaEm = publicadaEmDe(acao(eventoId, noticiaId, organizador, "publicacao")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("PUBLICADA"))
                .andReturn().getResponse().getContentAsString());

        assertThat(publicadaEmDe(acao(eventoId, noticiaId, organizador, "publicacao")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString())).isEqualTo(publicadaEm);
        assertThat(publicadaEmDe(acao(eventoId, noticiaId, organizador, "despublicacao")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("RASCUNHO"))
                .andReturn().getResponse().getContentAsString())).isEqualTo(publicadaEm);
        acao(eventoId, noticiaId, organizador, "despublicacao")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("RASCUNHO"));
        assertThat(publicadaEmDe(acao(eventoId, noticiaId, organizador, "publicacao")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString())).isEqualTo(publicadaEm);
    }

    private static Instant publicadaEmDe(String json) {
        return Instant.parse(JsonPath.read(json, "$.publicadaEm"));
    }

    private ResultActions acao(String eventoId, String noticiaId, Cookie organizador, String acao) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/noticias/" + noticiaId + "/" + acao)
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador));
    }

    private ResultActions criar(String eventoId, Cookie organizador, String titulo, String conteudo) throws Exception {
        return criar(eventoId, organizador, titulo, conteudo, null);
    }

    private ResultActions criar(String eventoId, Cookie organizador, String titulo, String conteudo, String capa)
            throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/noticias")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(titulo, conteudo, capa)));
    }

    private ResultActions atualizar(String eventoId, String noticiaId, Cookie organizador,
                                    String titulo, String conteudo, String capa) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/noticias/" + noticiaId)
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(titulo, conteudo, capa)));
    }

    private static String corpo(String titulo, String conteudo, String capa) {
        String capaJson = capa == null ? "" : ",\"capaImagemId\":\"" + capa + "\"";
        return "{\"titulo\":\"" + titulo + "\",\"conteudo\":\"" + conteudo.replace("\"", "\\\"") + "\"" + capaJson + "}";
    }

    private String enviarImagem(String eventoId, Cookie organizador) throws Exception {
        byte[] png = new byte[32];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(assinatura, 0, png, 0, assinatura.length);
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/imagens")
                        .file(new MockMultipartFile("arquivo", "a.png", MediaType.APPLICATION_OCTET_STREAM_VALUE, png))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "noticia-" + usuarioId + "@econference.test";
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
                        .content("{\"nome\":\"Congresso Noticia\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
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
