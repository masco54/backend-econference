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

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Site público: início (SPEC-API-30, RN-14, RN-21, RN-22, SEG-01, SEG-10; SPEC-TST-06). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class SitePublicoIT {

    private static final String SENHA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void sitePublicadoEhLidoSemLoginSemDiferenciarCaixaEMostraSoPaginasPublicadas() throws Exception {
        Cookie organizador = organizador();
        Csrf csrf = obterCsrf();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}").andExpect(status().isOk());

        String paginaPublicada = criarPagina(eventoId, organizador, "Sobre");
        publicarPagina(eventoId, organizador, paginaPublicada);
        criarPagina(eventoId, organizador, "Rascunho");
        publicarComSite(eventoId, endereco);
        definirPeriodo(eventoId, Instant.now().minus(Duration.ofDays(1)), Instant.now().plus(Duration.ofDays(10)), null);

        mockMvc.perform(get("/api/v1/site/" + endereco.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoSite").value(endereco))
                .andExpect(jsonPath("$.temaSite").value("PADRAO"))
                .andExpect(jsonPath("$.statusEvento").value("PUBLICADO"))
                .andExpect(jsonPath("$.inscricao.situacao").value("ABERTAS"))
                .andExpect(jsonPath("$.paginas.length()").value(1))
                .andExpect(jsonPath("$.paginas[0].endereco").value("sobre"))
                .andExpect(jsonPath("$.paginas[0].titulo").value("Sobre"))
                .andExpect(jsonPath("$.equipe").doesNotExist())
                .andExpect(jsonPath("$.inscritos").doesNotExist());
    }

    @Test
    void rascunhoEEnderecoDesconhecidoRetornam404() throws Exception {
        Cookie organizador = organizador();
        Csrf csrf = obterCsrf();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}").andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/site/" + endereco)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/site/" + enderecoUnico())).andExpect(status().isNotFound());
    }

    @Test
    void situacaoDaInscricaoSegueOPeriodoEOStatusDoEvento() throws Exception {
        Cookie organizador = organizador();
        Csrf csrf = obterCsrf();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}").andExpect(status().isOk());
        publicarComSite(eventoId, endereco);
        Instant agora = Instant.now();

        definirPeriodo(eventoId, null, null, null);
        situacao(endereco, "NAO_CONFIGURADAS");

        definirPeriodo(eventoId, agora.plus(Duration.ofDays(1)), agora.plus(Duration.ofDays(5)), null);
        situacao(endereco, "NAO_ABERTAS");

        definirPeriodo(eventoId, agora.minus(Duration.ofDays(1)), agora.plus(Duration.ofDays(5)), null);
        situacao(endereco, "ABERTAS");

        definirPeriodo(eventoId, agora.minus(Duration.ofDays(5)), agora.minus(Duration.ofDays(1)),
                agora.plus(Duration.ofDays(3)));
        situacao(endereco, "PRORROGADAS");

        definirPeriodo(eventoId, agora.minus(Duration.ofDays(5)), agora.minus(Duration.ofDays(1)), null);
        situacao(endereco, "ENCERRADAS");

        definirPeriodo(eventoId, agora.minus(Duration.ofDays(1)), agora.plus(Duration.ofDays(5)), null);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));
        situacao(endereco, "ENCERRADAS");
        mockMvc.perform(get("/api/v1/site/" + endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusEvento").value("ENCERRADO"));
    }

    @Test
    void noticiasPublicadasSaoListadasSemLoginPorPublicacaoDesc() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, obterCsrf(), "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        publicarComSite(eventoId, endereco);

        String primeira = criarNoticia(eventoId, organizador, "Primeira");
        publicarNoticia(eventoId, organizador, primeira);
        Thread.sleep(5);
        String segunda = criarNoticia(eventoId, organizador, "Segunda");
        publicarNoticia(eventoId, organizador, segunda);
        criarNoticia(eventoId, organizador, "Rascunho");

        mockMvc.perform(get("/api/v1/site/" + endereco + "/noticias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens[0].id").value(segunda))
                .andExpect(jsonPath("$.itens[1].id").value(primeira))
                .andExpect(jsonPath("$.itens[0].conteudo").doesNotExist());
    }

    @Test
    void noticiaESuaPaginaSoSaoLidasQuandoPublicadasNoProprioSite() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, obterCsrf(), "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        publicarComSite(eventoId, endereco);

        String noticia = criarNoticia(eventoId, organizador, "Publicada");
        publicarNoticia(eventoId, organizador, noticia);
        String rascunho = criarNoticia(eventoId, organizador, "Rascunho");
        String pagina = criarPagina(eventoId, organizador, "Contato");
        publicarPagina(eventoId, organizador, pagina);
        criarPagina(eventoId, organizador, "Oculta");

        mockMvc.perform(get("/api/v1/site/" + endereco + "/noticias/" + noticia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo").value("Conteudo da noticia"));
        mockMvc.perform(get("/api/v1/site/" + endereco + "/noticias/" + rascunho))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/site/" + endereco + "/paginas/contato"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo").value("<p>Texto</p>"));
        mockMvc.perform(get("/api/v1/site/" + endereco + "/paginas/oculta"))
                .andExpect(status().isNotFound());

        String outroEndereco = enderecoUnico();
        String outroEvento = criarEvento(organizador);
        definir(outroEvento, organizador, obterCsrf(), "{\"enderecoSite\":\"" + outroEndereco + "\"}")
                .andExpect(status().isOk());
        publicarComSite(outroEvento, outroEndereco);
        mockMvc.perform(get("/api/v1/site/" + outroEndereco + "/noticias/" + noticia))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/site/" + outroEndereco + "/paginas/contato"))
                .andExpect(status().isNotFound());
    }

    @Test
    void modalidadesAtivasSaoListadasPorOrdemComDisponibilidadeSemLogin() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = criarEvento(organizador);
        definir(eventoId, organizador, obterCsrf(), "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        criarModalidade(eventoId, organizador,
                "{\"nome\":\"Paga\",\"tipo\":\"PAGA\",\"preco\":10.00,\"quantidade\":1,\"ordem\":1,\"ativa\":true}");
        criarModalidade(eventoId, organizador,
                "{\"nome\":\"Gratuita\",\"tipo\":\"GRATUITA\",\"quantidade\":5,\"ordem\":2,\"ativa\":true}");
        criarModalidade(eventoId, organizador,
                "{\"nome\":\"Inativa\",\"tipo\":\"GRATUITA\",\"quantidade\":5,\"ordem\":0,\"ativa\":false}");
        jdbcTemplate.update("UPDATE evento.modalidades_inscricao SET vagas_ocupadas = quantidade WHERE evento_id = ? "
                + "AND nome = 'Paga'", UUID.fromString(eventoId));

        mockMvc.perform(get("/api/v1/site/" + endereco + "/modalidades"))
                .andExpect(status().isNotFound());

        publicarComSite(eventoId, endereco);

        mockMvc.perform(get("/api/v1/site/" + endereco + "/modalidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nome").value("Paga"))
                .andExpect(jsonPath("$[0].tipo").value("PAGA"))
                .andExpect(jsonPath("$[0].preco").value(10.0))
                .andExpect(jsonPath("$[0].disponibilidade").value("ESGOTADA"))
                .andExpect(jsonPath("$[1].nome").value("Gratuita"))
                .andExpect(jsonPath("$[1].preco").doesNotExist())
                .andExpect(jsonPath("$[1].disponibilidade").value("DISPONIVEL"));
    }

    @Test
    void previaSoEhVistaPelOrganizadorEMostraSoConteudoPublicadoEmQualquerStatus() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String paginaPublicada = criarPagina(eventoId, organizador, "Sobre");
        publicarPagina(eventoId, organizador, paginaPublicada);
        criarPagina(eventoId, organizador, "Rascunho");
        String noticiaRascunho = criarNoticia(eventoId, organizador, "Rascunho");
        criarModalidade(eventoId, organizador,
                "{\"nome\":\"Gratuita\",\"tipo\":\"GRATUITA\",\"quantidade\":5,\"ordem\":1,\"ativa\":true}");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoSite").value((Object) null))
                .andExpect(jsonPath("$.statusEvento").value("RASCUNHO"))
                .andExpect(jsonPath("$.paginas.length()").value(1))
                .andExpect(jsonPath("$.paginas[0].endereco").value("sobre"));
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa/paginas/sobre").cookie(organizador))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa/paginas/rascunho").cookie(organizador))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa/noticias/" + noticiaRascunho)
                        .cookie(organizador))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa/modalidades").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].disponibilidade").value("DISPONIVEL"));

        Cookie naoMembro = organizador();
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/previa").cookie(naoMembro))
                .andExpect(status().isNotFound());
    }

    private void criarModalidade(String eventoId, Cookie organizador, String corpo) throws Exception {
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated());
    }

    private String criarNoticia(String eventoId, Cookie organizador, String titulo) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/noticias")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"conteudo\":\"Conteudo da noticia\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private void publicarNoticia(String eventoId, Cookie organizador, String noticiaId) throws Exception {
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/noticias/" + noticiaId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());
    }

    private void situacao(String endereco, String esperada) throws Exception {
        mockMvc.perform(get("/api/v1/site/" + endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscricao.situacao").value(esperada));
    }

    private ResultActions definir(String eventoId, Cookie organizador, Csrf csrf, String corpo) throws Exception {
        return mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private String criarPagina(String eventoId, Cookie organizador, String titulo) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"conteudo\":\"<p>Texto</p>\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private void publicarPagina(String eventoId, Cookie organizador, String paginaId) throws Exception {
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas/" + paginaId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());
    }

    private void publicarComSite(String eventoId, String endereco) {
        UUID id = UUID.fromString(eventoId);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO', publicado_em = now() WHERE id = ?", id);
        jdbcTemplate.update("INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES (?, ?)",
                endereco, id);
    }

    private void definirPeriodo(String eventoId, Instant inicio, Instant termino, Instant prorrogacao) {
        jdbcTemplate.update("UPDATE evento.eventos SET inscricao_inicio_utc = ?, inscricao_termino_utc = ?, "
                        + "inscricao_prorrogacao_utc = ? WHERE id = ?",
                ts(inicio), ts(termino), ts(prorrogacao), UUID.fromString(eventoId));
    }

    private static Timestamp ts(Instant instante) {
        return instante == null ? null : Timestamp.from(instante);
    }

    private static String enderecoUnico() {
        return "site-" + UUID.randomUUID().toString().substring(0, 12);
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "site-publico-" + usuarioId + "@econference.test";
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
                        .content("{\"nome\":\"Congresso Público\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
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
