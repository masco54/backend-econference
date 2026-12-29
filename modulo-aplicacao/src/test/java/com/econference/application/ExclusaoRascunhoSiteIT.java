package com.econference.application;

import com.econference.EConferenceApplication;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exclusão de rascunho vencido remove conteúdo do site e arquivos, preservando a auditoria (SPEC-RN-14, SPEC-DAD-11, SPEC-SEG-11). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ExclusaoRascunhoSiteIT {

    private static final String SENHA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.site.imagens.diretorio}")
    private String diretorioImagens;

    @Test
    void excluirRascunhoVencido_removeConteudoDoSiteEArquivosEPreservaAuditoria() throws Exception {
        Cookie organizador = usuario("ORGANIZADOR");
        Cookie administrador = usuario("ADMINISTRADOR");
        String eventoId = criarEvento(organizador);

        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/imagens")
                        .file(new MockMultipartFile("arquivo", "a.png", MediaType.APPLICATION_OCTET_STREAM_VALUE, png()))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isCreated())
                .andReturn();
        String imagemId = JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
        String arquivoImagem = jdbcTemplate.queryForObject(
                "SELECT arquivo FROM evento.imagens_site WHERE id = ?", String.class, UUID.fromString(imagemId));
        Path arquivo = Path.of(diretorioImagens).toAbsolutePath().normalize().resolve(arquivoImagem);
        assertThat(Files.exists(arquivo)).isTrue();

        csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/paginas")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Programação\",\"conteudo\":\"Conteúdo\",\"endereco\":\"programacao\"}"))
                .andExpect(status().isCreated());

        jdbcTemplate.update("INSERT INTO evento.convites_organizador (id, evento_id, email, situacao, hash_token, "
                        + "convidado_em, enviado_em, expira_em) VALUES (?, ?, ?, 'PENDENTE', ?, now(), now(), now())",
                UUID.randomUUID(), UUID.fromString(eventoId), "convidado-" + UUID.randomUUID() + "@econference.test",
                hashAleatorio());
        jdbcTemplate.update("UPDATE evento.eventos SET criado_em = now() - interval '40 days' WHERE id = ?",
                UUID.fromString(eventoId));

        csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), administrador))
                .andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.eventos WHERE id = ?", Integer.class, UUID.fromString(eventoId))).isZero();
        assertThat(contar("evento.paginas", eventoId)).isZero();
        assertThat(contar("evento.imagens_site", eventoId)).isZero();
        assertThat(contar("evento.convites_organizador", eventoId)).isZero();
        assertThat(Files.exists(arquivo)).isFalse();
    }

    @Test
    void excluirRascunhoVencido_preservaRegistroDeAuditoria() throws Exception {
        Cookie organizador = usuario("ORGANIZADOR");
        Cookie administrador = usuario("ADMINISTRADOR");
        String eventoId = criarEvento(organizador);
        UUID convite = UUID.randomUUID();
        UUID ator = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO evento.auditoria_equipe (id, evento_id, convite_id, ator_usuario_id, acao, "
                        + "email_alvo, ocorrido_em) VALUES (?, ?, ?, ?, 'CONVIDADO', 'convidado@econference.test', now())",
                UUID.randomUUID(), UUID.fromString(eventoId), convite, ator);
        jdbcTemplate.update("UPDATE evento.eventos SET criado_em = now() - interval '40 days' WHERE id = ?",
                UUID.fromString(eventoId));

        Csrf csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), administrador))
                .andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.auditoria_equipe WHERE evento_id = ?", Integer.class,
                UUID.fromString(eventoId))).isEqualTo(1);
    }

    private Integer contar(String tabela, String eventoId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + tabela + " WHERE evento_id = ?", Integer.class, UUID.fromString(eventoId));
    }

    private static String hashAleatorio() {
        return UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
    }

    private static byte[] png() {
        byte[] c = new byte[32];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(assinatura, 0, c, 0, assinatura.length);
        return c;
    }

    private Cookie usuario(String papel) throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = papel.toLowerCase() + "-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, ?)",
                usuarioId, papel);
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
                        .content("{\"nome\":\"Rascunho Vencido\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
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
