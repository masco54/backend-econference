package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CriacaoRapidaControladorIT {

    private static final String URL = "/api/v1/eventos/criacao-rapida";
    private static final String SENHA_VALIDA = "Senha@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private PortaRepositorioEvento repositorioEvento;

    @Test
    void criacaoRapida_retorna201ComCookieContaOrganizadorEEventoRascunho() throws Exception {
        String email = emailUnico();

        var resultado = postComCsrf(ip("10.1.0.1"),
                corpo("Congresso Rápido", email.toUpperCase(), SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Set-Cookie", containsString("auth_token=")))
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andExpect(jsonPath("$.usuario.email").value(email))
                .andExpect(jsonPath("$.usuario.emailVerificado").value(false))
                .andExpect(jsonPath("$.usuario.papeis.length()").value(2))
                .andExpect(jsonPath("$.usuario.papeis", hasItems("ORGANIZADOR", "PARTICIPANTE")))
                .andExpect(jsonPath("$.usuario.hashSenha").doesNotExist())
                .andReturn();

        String usuarioId = JsonPath.read(resultado.getResponse().getContentAsString(), "$.usuarioId");
        String eventoId = JsonPath.read(resultado.getResponse().getContentAsString(), "$.eventoId");

        String titulo = jdbcTemplate.queryForObject(
                "SELECT titulo FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
        assertThat(titulo).isEqualTo("Congresso Rápido");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM autenticacao.usuarios WHERE email = ? AND id = ?",
                Integer.class, email, UUID.fromString(usuarioId))).isEqualTo(1);
    }

    @Test
    void criacaoRapida_comEmailJaCadastradoEmQualquerCaixa_retorna409SemNovasLinhas() throws Exception {
        String email = emailUnico();
        postComCsrf(ip("10.1.0.2"), corpo("Evento Base", email, SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isCreated());
        int usuariosAntes = contarUsuarios();

        postComCsrf(ip("10.1.0.2"), corpo("Outro Evento", email.toUpperCase(), SENHA_VALIDA, "WORKSHOP"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_CADASTRADO"));

        assertThat(contarUsuarios()).isEqualTo(usuariosAntes);
    }

    @Test
    void criacaoRapida_senhaForaDoIntervalo_retorna400() throws Exception {
        postComCsrf(ip("10.1.0.3"), corpo("Evento Teste", emailUnico(), senhaComTamanho(7), "SEMINARIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.detalhes.senha").exists());

        postComCsrf(ip("10.1.0.3"), corpo("Evento Teste", emailUnico(), senhaComTamanho(101), "SEMINARIO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void criacaoRapida_senhaNasBordasDeBytesEhAceitaOuRejeitadaComValidacao() throws Exception {
        postComCsrf(ip("10.1.0.6"), corpo("Evento Teste", emailUnico(), senhaComTamanho(8), "SEMINARIO"))
                .andExpect(status().isCreated());
        postComCsrf(ip("10.1.0.6"), corpo("Evento Teste", emailUnico(), senhaComTamanho(72), "SEMINARIO"))
                .andExpect(status().isCreated());
        postComCsrf(ip("10.1.0.6"), corpo("Evento Teste", emailUnico(), senhaComTamanho(100), "SEMINARIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.detalhes.senha").exists());
    }

    @Test
    void criacaoRapida_contaTodaTentativaEBloqueiaAOnzeaviaComRetryAfter() throws Exception {
        RequestPostProcessor origem = ip("10.1.0.4");
        for (int i = 0; i < 10; i++) {
            postComCsrf(origem, corpo("Ev", "invalido", SENHA_VALIDA, "CONGRESSO"))
                    .andExpect(status().isBadRequest());
        }

        postComCsrf(origem, corpo("Evento Valido", emailUnico(), SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.codigo").value("LIMITE_TENTATIVAS_EXCEDIDO"));
    }

    @Test
    void criacaoRapida_falhaNaCriacaoDoEventoFazRollbackDeContaESessao() throws Exception {
        String email = emailUnico();
        doThrow(new IllegalStateException("falha simulada"))
                .when(repositorioEvento).salvar(any());

        postComCsrf(ip("10.1.0.5"), corpo("Evento Rollback", email, SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().is5xxServerError());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM autenticacao.usuarios WHERE email = ?", Integer.class, email)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM autenticacao.sessoes_usuario s "
                        + "JOIN autenticacao.usuarios u ON u.id = s.usuario_id WHERE u.email = ?",
                Integer.class, email)).isZero();
    }

    @Test
    void criacaoRapida_gravaNomeESobrenomeNaContaEDevolveEmUsuario() throws Exception {
        String email = emailUnico();

        var resultado = postComCsrf(ip("10.1.0.8"),
                corpoComNomes("Marina", "Souza", "Congresso Nomes", email, SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.primeiroNome").value("Marina"))
                .andExpect(jsonPath("$.usuario.sobrenome").value("Souza"))
                .andReturn();

        String usuarioId = JsonPath.read(resultado.getResponse().getContentAsString(), "$.usuarioId");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT primeiro_nome || ' ' || sobrenome FROM autenticacao.usuarios WHERE id = ?",
                String.class, UUID.fromString(usuarioId))).isEqualTo("Marina Souza");
    }

    @Test
    void criacaoRapida_nomeOuSobrenomeAusenteOuForaDeTamanhoRetorna400SemContaNemEvento() throws Exception {
        int usuariosAntes = contarUsuarios();
        int eventosAntes = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM evento.eventos", Integer.class);

        postComCsrf(ip("10.1.0.9"),
                "{\"nomeEvento\":\"Sem Nome\",\"email\":\"" + emailUnico() + "\",\"senha\":\"" + SENHA_VALIDA
                        + "\",\"tipoEvento\":\"CONGRESSO\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.detalhes.primeiroNome").exists())
                .andExpect(jsonPath("$.detalhes.sobrenome").exists());
        postComCsrf(ip("10.1.0.9"), corpoComNomes("A", "Silva", "Ev Curto", emailUnico(), SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes.primeiroNome").exists());
        postComCsrf(ip("10.1.0.9"),
                corpoComNomes("Ana", "S".repeat(51), "Ev Longo", emailUnico(), SENHA_VALIDA, "CONGRESSO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes.sobrenome").exists());

        assertThat(contarUsuarios()).isEqualTo(usuariosAntes);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM evento.eventos", Integer.class))
                .isEqualTo(eventosAntes);
    }

    private ResultActions postComCsrf(RequestPostProcessor origem, String corpo) throws Exception {
        var csrf = obterCsrf();
        return mockMvc.perform(post(URL)
                .with(origem)
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private int contarUsuarios() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM autenticacao.usuarios", Integer.class);
    }

    private static RequestPostProcessor ip(String endereco) {
        return request -> {
            request.setRemoteAddr(endereco);
            return request;
        };
    }

    private static String emailUnico() {
        return "rapida-" + UUID.randomUUID() + "@econference.test";
    }

    private static String senhaComTamanho(int tamanho) {
        return "Aa1" + "x".repeat(tamanho - 3);
    }

    private static String corpo(String nome, String email, String senha, String tipo) {
        return corpoComNomes("Ana", "Silva", nome, email, senha, tipo);
    }

    private static String corpoComNomes(String primeiroNome, String sobrenome, String nome, String email, String senha,
                                        String tipo) {
        return "{\"primeiroNome\":\"" + primeiroNome + "\",\"sobrenome\":\"" + sobrenome
                + "\",\"nomeEvento\":\"" + nome + "\",\"email\":\"" + email + "\",\"senha\":\"" + senha
                + "\",\"tipoEvento\":\"" + tipo + "\"}";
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
