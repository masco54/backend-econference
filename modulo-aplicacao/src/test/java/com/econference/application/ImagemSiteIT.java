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

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Imagens do site: envio por organizador e leitura pública por UUID (SPEC-API-29, 39; SPEC-ERR-16; SPEC-SEG-07). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ImagemSiteIT {

    private static final String SENHA = "Senha@1234";
    private static final long LIMITE_MAIS_UM_BYTE = 10L * 1024 * 1024 + 1;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void enviaPngJpegEWebpPeloConteudoELeEmRotaPublica() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);

        enviar(eventoId, organizador, "a.png", png())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoMidia").value("image/png"))
                .andExpect(jsonPath("$.tamanho").value(png().length))
                .andExpect(jsonPath("$.url").exists());
        enviar(eventoId, organizador, "b.jpg", jpeg())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoMidia").value("image/jpeg"));
        ResultActions webp = enviar(eventoId, organizador, "c.webp", webp())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoMidia").value("image/webp"));

        String imagemId = JsonPath.read(webp.andReturn().getResponse().getContentAsString(), "$.id");
        mockMvc.perform(get("/api/v1/imagens/" + imagemId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/webp"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void recusaFalsoPngComTipoInvalido() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        byte[] falso = "isto nao e uma imagem".getBytes(StandardCharsets.UTF_8);

        enviar(eventoId, organizador, "falso.png", falso)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("IMAGEM_TIPO_INVALIDO"));
    }

    @Test
    void recusaAcimaDe10MbComCodigoDeImagem() throws Exception {
        Cookie organizador = organizador();
        String eventoId = criarEvento(organizador);
        byte[] grande = new byte[(int) LIMITE_MAIS_UM_BYTE];
        System.arraycopy(png(), 0, grande, 0, png().length);

        enviar(eventoId, organizador, "grande.png", grande)
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.codigo").value("IMAGEM_TAMANHO_EXCEDIDO"));
    }

    @Test
    void imagemInexistenteRespondeNaoEncontrado() throws Exception {
        mockMvc.perform(get("/api/v1/imagens/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void outroOrganizadorNaoEnviaParaEventoAlheio() throws Exception {
        String eventoId = criarEvento(organizador());
        Cookie outro = organizador();

        enviar(eventoId, outro, "a.png", png())
                .andExpect(status().isNotFound());
    }

    private ResultActions enviar(String eventoId, Cookie organizador, String nome, byte[] conteudo) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/imagens")
                .file(new MockMultipartFile("arquivo", nome, MediaType.APPLICATION_OCTET_STREAM_VALUE, conteudo))
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador));
    }

    private static byte[] png() {
        byte[] c = new byte[32];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(assinatura, 0, c, 0, assinatura.length);
        return c;
    }

    private static byte[] jpeg() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 0, 0};
    }

    private static byte[] webp() {
        return "RIFF\u0000\u0000\u0000\u0000WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "imagem-" + usuarioId + "@econference.test";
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
                        .content("{\"nome\":\"Congresso Imagem\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private Csrf obterCsrf() throws Exception {
        var result = mockMvc.perform(get("/api/v1/autenticacao/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        return new Csrf(token, result.getResponse().getCookie("XSRF-TOKEN"));
    }

    private record Csrf(String token, Cookie cookie) {}
}
