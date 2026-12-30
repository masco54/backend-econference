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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Endereço do site via API (SPEC-API-11, 12; SPEC-RN-15 a 17; SPEC-TST-05). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class SiteEventoIT {

    private static final String SENHA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void rascunhoGravaRepeteENormalizaELimpaComNull() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();

        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"  Site-Rascunho-A \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoSite").value("site-rascunho-a"));
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"site-rascunho-b\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoSite").value("site-rascunho-b"));
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoSite").doesNotExist());
    }

    @Test
    void reservadoEFormatoInvalidoSaoRecusados() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();

        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"Assets\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_RESERVADO"));
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"ab--cd\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void publicadoSemEnderecoReservaUmaVezERecusaAlteracao() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();
        publicar(eventoId);
        String endereco = enderecoUnico();

        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        Integer reservas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.enderecos_publicados WHERE endereco = ? AND evento_id = ?",
                Integer.class, endereco, UUID.fromString(eventoId));
        assertThat(reservas).isEqualTo(1);

        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + enderecoUnico() + "\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":null}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));
    }

    @Test
    void enderecoJaPublicadoPorOutroEventoEhIndisponivelEAparecEmUso() throws Exception {
        Cookie organizador = organizador();
        Csrf csrf = obterCsrf();
        String endereco = enderecoUnico();

        String primeiro = criarEvento(organizador);
        publicar(primeiro);
        definir(primeiro, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}").andExpect(status().isOk());

        String segundo = criarEvento(organizador);
        definir(segundo, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_INDISPONIVEL"));
        publicar(segundo);
        definir(segundo, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ENDERECO_INDISPONIVEL"));

        disponibilidade(segundo, organizador, endereco)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivel").value(false))
                .andExpect(jsonPath("$.motivo").value("EM_USO"));
        disponibilidade(primeiro, organizador, endereco)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivel").value(true))
                .andExpect(jsonPath("$.motivo").doesNotExist());
    }

    @Test
    void disponibilidadeInformaFormatoEReservado() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        disponibilidade(eventoId, organizador, "  LOGIN ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco").value("login"))
                .andExpect(jsonPath("$.motivo").value("RESERVADO"));
        disponibilidade(eventoId, organizador, "a-")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivel").value(false))
                .andExpect(jsonPath("$.motivo").value("FORMATO_INVALIDO"));
    }

    @Test
    void sugestaoNaoGravaERespeitaReservadoEEmUso() throws Exception {
        Cookie organizador = organizador();
        Csrf csrf = obterCsrf();
        String token = UUID.randomUUID().toString().substring(0, 8);
        String base = "sugestao-" + token;

        String eventoId = criarEventoNomeado(organizador, "Sugestao " + token);
        sugestao(eventoId, organizador)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco").value(base));
        String gravado = jdbcTemplate.queryForObject(
                "SELECT endereco_site FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
        assertThat(gravado).isNull();

        String outro = criarEvento(organizador);
        publicar(outro);
        definir(outro, organizador, csrf, "{\"enderecoSite\":\"" + base + "\"}").andExpect(status().isOk());
        sugestao(eventoId, organizador)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco").value(base + "-2"));

        String reservado = criarEventoNomeado(organizador, "Login");
        sugestao(reservado, organizador)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco").value("login-2"));
    }

    @Test
    void designPadraoEhRetornadoSemBanner() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/site/design").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corPrimaria").value("#1D4ED8"))
                .andExpect(jsonPath("$.bannerUrl").doesNotExist())
                .andExpect(jsonPath("$.secoes[?(@.chave=='sobre')].ativa").value(true))
                .andExpect(jsonPath("$.secoes[?(@.chave=='paginas')].ativa").value(true))
                .andExpect(jsonPath("$.secoes[?(@.chave=='sobre')].ordem").value(0))
                .andExpect(jsonPath("$.template").value("MODERNO"));
    }

    @Test
    void designGravadoAparecePeloSitePublico() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String endereco = enderecoUnico();
        Csrf csrf = obterCsrf();
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        publicar(eventoId);
        jdbcTemplate.update("INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES (?, ?)",
                endereco, UUID.fromString(eventoId));

        definirDesign(eventoId, organizador, csrf, "{\"corPrimaria\":\"#ff0000\",\"corSecundaria\":\"#00ff00\","
                        + "\"corTexto\":\"#111111\",\"corFundo\":\"#fafafa\",\"bannerFocoX\":10,\"bannerFocoY\":90,"
                        + "\"secoes\":[{\"chave\":\"paginas\",\"ativa\":true,\"ordem\":0},"
                        + "{\"chave\":\"noticias\",\"ativa\":true,\"ordem\":1},"
                        + "{\"chave\":\"botaoInscricao\",\"ativa\":true,\"ordem\":2},"
                        + "{\"chave\":\"sobre\",\"ativa\":false,\"ordem\":3}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corPrimaria").value("#FF0000"))
                .andExpect(jsonPath("$.secoes[?(@.chave=='sobre')].ativa").value(false))
                .andExpect(jsonPath("$.secoes[0].chave").value("paginas"))
                .andExpect(jsonPath("$.template").value("MODERNO"));

        mockMvc.perform(get("/api/v1/site/" + endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.design.corPrimaria").value("#FF0000"))
                .andExpect(jsonPath("$.design.bannerFocoY").value(90))
                .andExpect(jsonPath("$.design.secoes[0].chave").value("paginas"))
                .andExpect(jsonPath("$.design.secoes[?(@.chave=='sobre')].ativa").value(false))
                .andExpect(jsonPath("$.design.template").value("MODERNO"));
    }

    @Test
    void designRecusaSecaoComOrdemRepetida() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        definirDesign(eventoId, organizador, obterCsrf(),
                "{\"corPrimaria\":\"#1D4ED8\",\"corSecundaria\":\"#0F766E\",\"corTexto\":\"#1F2937\","
                        + "\"corFundo\":\"#FFFFFF\",\"bannerFocoX\":50,\"bannerFocoY\":50,"
                        + "\"secoes\":[{\"chave\":\"sobre\",\"ativa\":true,\"ordem\":0},"
                        + "{\"chave\":\"botaoInscricao\",\"ativa\":true,\"ordem\":0},"
                        + "{\"chave\":\"noticias\",\"ativa\":true,\"ordem\":2},"
                        + "{\"chave\":\"paginas\",\"ativa\":true,\"ordem\":3}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void conteudoGravadoAparecePeloSitePublicoELimpaCamposEmBranco() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String endereco = enderecoUnico();
        Csrf csrf = obterCsrf();
        definir(eventoId, organizador, csrf, "{\"enderecoSite\":\"" + endereco + "\"}")
                .andExpect(status().isOk());
        publicar(eventoId);
        jdbcTemplate.update("INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES (?, ?)",
                endereco, UUID.fromString(eventoId));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site/conteudo")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"headline\":\"  Encontro  \",\"subheadline\":\"   \","
                                + "\"contatoEmail\":\"contato@exemplo.com\",\"contatoTelefone\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Encontro"))
                .andExpect(jsonPath("$.subheadline").doesNotExist());

        mockMvc.perform(get("/api/v1/site/" + endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo.headline").value("Encontro"))
                .andExpect(jsonPath("$.conteudo.contatoEmail").value("contato@exemplo.com"));
    }

    @Test
    void conteudoRecusaEmailInvalido() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site/conteudo")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contatoEmail\":\"nao-e-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void designRecusaTemplateDiferenteDeModerno() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        definirDesign(eventoId, organizador, obterCsrf(),
                "{\"corPrimaria\":\"#1D4ED8\",\"corSecundaria\":\"#0F766E\",\"corTexto\":\"#1F2937\","
                        + "\"corFundo\":\"#FFFFFF\",\"bannerFocoX\":50,\"bannerFocoY\":50,\"template\":\"CLASSICO\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void designRecusaCorForaDoFormatoHexadecimal() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        definirDesign(eventoId, organizador, obterCsrf(),
                "{\"corPrimaria\":\"azul\",\"corSecundaria\":\"#00ff00\",\"corTexto\":\"#111111\","
                        + "\"corFundo\":\"#fafafa\",\"bannerFocoX\":50,\"bannerFocoY\":50}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void bannerDeOutroEventoOuAcimaDe5MbEhRecusado() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        String outroEventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();
        String corpoComBanner = "{\"corPrimaria\":\"#1D4ED8\",\"corSecundaria\":\"#0F766E\",\"corTexto\":\"#1F2937\","
                + "\"corFundo\":\"#FFFFFF\",\"bannerImagemId\":\"%s\",\"bannerFocoX\":50,\"bannerFocoY\":50}";

        definirDesign(eventoId, organizador, csrf, String.format(corpoComBanner,
                imagemSite(outroEventoId, 1024)))
                .andExpect(status().isBadRequest());
        definirDesign(eventoId, organizador, csrf, String.format(corpoComBanner,
                imagemSite(eventoId, 5L * 1024 * 1024 + 1)))
                .andExpect(status().isBadRequest());
        definirDesign(eventoId, organizador, csrf, String.format(corpoComBanner,
                imagemSite(eventoId, 5L * 1024 * 1024)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bannerUrl").exists());
    }

    private ResultActions definirDesign(String eventoId, Cookie organizador, Csrf csrf, String corpo)
            throws Exception {
        return mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site/design")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private String imagemSite(String eventoId, long tamanho) {
        UUID imagemId = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO evento.imagens_site (id, evento_id, arquivo, tipo_midia, tamanho, criado_por) "
                        + "VALUES (?, ?, ?, 'image/png', ?, ?)",
                imagemId, UUID.fromString(eventoId), imagemId + ".png", tamanho, UUID.randomUUID());
        return imagemId.toString();
    }

    private ResultActions sugestao(String eventoId, Cookie organizador) throws Exception {
        return mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/site/endereco/sugestao").cookie(organizador));
    }

    private ResultActions definir(String eventoId, Cookie organizador,
                                                                       Csrf csrf, String corpo) throws Exception {
        return mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions disponibilidade(String eventoId, Cookie organizador,
                                                                               String endereco) throws Exception {
        return mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/site/endereco/disponibilidade")
                .param("endereco", endereco).cookie(organizador));
    }

    private void publicar(String eventoId) {
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO', publicado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));
    }

    private static String enderecoUnico() {
        return "site-" + UUID.randomUUID().toString().substring(0, 12);
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "site-" + usuarioId + "@econference.test";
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
        return criarEventoNomeado(jwt, "Congresso Site");
    }

    private String criarEventoNomeado(Cookie jwt, String nome) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + nome + "\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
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
