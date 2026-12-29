package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.evento.dominio.TokenInscricao;
import com.econference.utilitario.contrato.DadosInscricaoEmail;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Inscricao publica confirmada (SPEC-API-31, SPEC-DEC-05, SPEC-RN-23 a RN-26; SPEC-TST-08). */
@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class InscricaoSiteIT {

    private static final String SENHA = "Senha@1234";

    @MockitoBean
    private PortaNotificacaoEmail portaNotificacaoEmail;

    @Value("${app.inscricao.token-segredo}")
    private String tokenSegredo;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void inscricaoSemLoginEhConfirmadaSemTokenENaoGravaTokenBruto() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/site/" + endereco + "/inscricoes")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoInscricao(modalidadeId, "Ana", "Silva", "Ana@Exemplo.com", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("CONFIRMADA"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.modalidadeNome").value("Ouvinte"))
                .andExpect(jsonPath("$.cobrado").value(false))
                .andExpect(jsonPath("$.valor").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.inscricoes WHERE evento_id = ? AND token_semente IS NOT NULL "
                        + "AND hash_token IS NOT NULL AND cobrado = FALSE", Integer.class, UUID.fromString(eventoId)))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT vagas_ocupadas FROM evento.modalidades_inscricao WHERE id = ?", Integer.class,
                UUID.fromString(modalidadeId))).isEqualTo(1);
    }

    @Test
    void aceitePrivacidadeFalsoEhRecusadoComoValidacao() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/site/" + endereco + "/inscricoes")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoInscricao(modalidadeId, "Ana", "Silva", "ana@exemplo.com", false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailRepetidoNoMesmoEventoRecusaMasEmOutroEventoAceita() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(endereco, modalidadeId, "bia@exemplo.com").andExpect(status().isCreated());

        inscrever(endereco, modalidadeId, "BIA@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_INSCRITO"));

        String outroEndereco = enderecoUnico();
        String outroEvento = eventoPublicadoComInscricoesAbertas(organizador, outroEndereco);
        String outraModalidade = criarModalidade(outroEvento, organizador,
                "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\",\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(outroEndereco, outraModalidade, "bia@exemplo.com").andExpect(status().isCreated());
    }

    @Test
    void periodoFechadoEhRecusadoComCodigoDeSituacao() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        Instant agora = Instant.now();

        definirPeriodo(eventoId, agora.plus(Duration.ofDays(1)), agora.plus(Duration.ofDays(5)));
        inscrever(endereco, modalidadeId, "c@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("INSCRICOES_NAO_ABERTAS"));

        definirPeriodo(eventoId, agora.minus(Duration.ofDays(5)), agora.minus(Duration.ofDays(1)));
        inscrever(endereco, modalidadeId, "c@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("INSCRICOES_ENCERRADAS"));
    }

    @Test
    void modalidadeDeOutroEventoEhIndisponivelEPagaGravaValor() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String outroEvento = eventoPublicadoComInscricoesAbertas(organizador, enderecoUnico());
        String modalidadeOutro = criarModalidade(outroEvento, organizador,
                "{\"nome\":\"Outra\",\"tipo\":\"GRATUITA\",\"quantidade\":10,\"ordem\":1,\"ativa\":true}");

        inscrever(endereco, modalidadeOutro, "d@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("MODALIDADE_INDISPONIVEL"));

        String paga = criarModalidade(eventoId, organizador,
                "{\"nome\":\"Completa\",\"tipo\":\"PAGA\",\"preco\":150.00,\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/site/" + endereco + "/inscricoes")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoInscricao(paga, "Dan", "Lima", "d@exemplo.com", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoModalidade").value("PAGA"))
                .andExpect(jsonPath("$.valor").value(150.00))
                .andExpect(jsonPath("$.cobrado").value(false));
    }

    @Test
    void vinteInscricoesSimultaneasComUmaVagaConfirmamSomenteUma() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Unica\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":1,\"ordem\":1,\"ativa\":true}");

        int threads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch partida = new CountDownLatch(1);
        List<Future<Integer>> respostas = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            String email = "concorrente" + i + "@exemplo.com";
            respostas.add(executor.submit(() -> {
                partida.await();
                return inscrever(endereco, modalidadeId, email).andReturn().getResponse().getStatus();
            }));
        }
        partida.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> resposta : respostas) {
            statuses.add(resposta.get());
        }
        executor.shutdown();

        assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 409).count()).isEqualTo(19);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT vagas_ocupadas FROM evento.modalidades_inscricao WHERE id = ?", Integer.class,
                UUID.fromString(modalidadeId))).isEqualTo(1);
    }

    @Test
    void confirmacaoEnviaEmailComLinkDeAcompanhamentoEMarcaEnvio() throws Exception {
        reset(portaNotificacaoEmail);
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");

        inscrever(endereco, modalidadeId, "Eva@Exemplo.com").andExpect(status().isCreated());

        ArgumentCaptor<DadosInscricaoEmail> captor = ArgumentCaptor.forClass(DadosInscricaoEmail.class);
        verify(portaNotificacaoEmail, timeout(5000)).enviarInscricaoConfirmada(captor.capture());
        DadosInscricaoEmail dados = captor.getValue();
        assertThat(dados.destinatario()).isEqualTo("eva@exemplo.com");
        assertThat(dados.modalidadePaga()).isFalse();
        String semente = jdbcTemplate.queryForObject(
                "SELECT token_semente FROM evento.inscricoes WHERE evento_id = ?", String.class, UUID.fromString(eventoId));
        assertThat(dados.tokenBruto()).isEqualTo(TokenInscricao.tokenDe(tokenSegredo, semente));
        aguardar(() -> contarInscricoesComEnvio(eventoId) == 1);
    }

    @Test
    void falhaDeEnvioMantemInscricaoSemMarcarEnvio() throws Exception {
        reset(portaNotificacaoEmail);
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        doThrow(new MailSendException("smtp indisponivel")).when(portaNotificacaoEmail)
                .enviarInscricaoConfirmada(any());

        inscrever(endereco, modalidadeId, "f@exemplo.com").andExpect(status().isCreated());

        verify(portaNotificacaoEmail, timeout(5000)).enviarInscricaoConfirmada(any());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.inscricoes WHERE evento_id = ?", Integer.class,
                UUID.fromString(eventoId))).isEqualTo(1);
        assertThat(contarInscricoesComEnvio(eventoId)).isZero();
    }

    @Test
    void repetirEmailEmOutraCaixaReenviaMesmoLinkSemNovaInscricao() throws Exception {
        reset(portaNotificacaoEmail);
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");

        inscrever(endereco, modalidadeId, "Dup@Exemplo.com").andExpect(status().isCreated());
        inscrever(endereco, modalidadeId, "dup@exemplo.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_INSCRITO"));

        ArgumentCaptor<DadosInscricaoEmail> captor = ArgumentCaptor.forClass(DadosInscricaoEmail.class);
        verify(portaNotificacaoEmail, timeout(5000).times(2)).enviarInscricaoConfirmada(captor.capture());
        assertThat(captor.getAllValues().get(1).destinatario()).isEqualTo("dup@exemplo.com");
        assertThat(captor.getAllValues().get(1).tokenBruto()).isEqualTo(captor.getAllValues().get(0).tokenBruto());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.inscricoes WHERE evento_id = ?", Integer.class,
                UUID.fromString(eventoId))).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT vagas_ocupadas FROM evento.modalidades_inscricao WHERE id = ?", Integer.class,
                UUID.fromString(modalidadeId))).isEqualTo(1);
    }

    @Test
    void repetirEmailComVagasEsgotadasRespondeEsgotadaSemReenviar() throws Exception {
        reset(portaNotificacaoEmail);
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":1,\"ordem\":1,\"ativa\":true}");

        inscrever(endereco, modalidadeId, "cheio@exemplo.com").andExpect(status().isCreated());
        inscrever(endereco, modalidadeId, "cheio@exemplo.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("MODALIDADE_ESGOTADA"));

        verify(portaNotificacaoEmail, timeout(5000).times(1)).enviarInscricaoConfirmada(any());
        verify(portaNotificacaoEmail, after(300).times(1)).enviarInscricaoConfirmada(any());
    }

    @Test
    void listaDeInscritosVemDoPrincipalEmOrdemDecrescenteComPaginaMaxima50() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(endereco, modalidadeId, "primeiro.lista@exemplo.com").andExpect(status().isCreated());
        inscrever(endereco, modalidadeId, "segundo.lista@exemplo.com").andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes")
                        .param("pagina", "0").param("tamanho", "1").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].email").value("segundo.lista@exemplo.com"))
                .andExpect(jsonPath("$.itens[0].modalidadeNome").value("Ouvinte"))
                .andExpect(jsonPath("$.itens[0].token").doesNotExist())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.tamanho").value(1));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes")
                        .param("tamanho", "500").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamanho").value(50));
    }

    @Test
    void listaDeInscritosAceitaConvidadoERecusaNaoMembroComNaoEncontrado() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(endereco, modalidadeId, "lista.convidado@exemplo.com").andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes").cookie(convidadoAceito(eventoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes").cookie(organizador()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void csvDeInscritosTemBomCabecalhoOrdemCrescenteDataSaoPauloEFormulaNeutralizada() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(endereco, modalidadeId, "primeiro.csv@exemplo.com").andExpect(status().isCreated());
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/site/" + endereco + "/inscricoes")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoInscricao(modalidadeId, "=1+1", "Teste", "formula.csv@exemplo.com", true)))
                .andExpect(status().isCreated());
        jdbcTemplate.update("UPDATE evento.inscricoes SET criado_em = ? WHERE evento_id = ? AND email = ?",
                Timestamp.from(Instant.parse("2029-12-31T02:30:00Z")), UUID.fromString(eventoId),
                "primeiro.csv@exemplo.com");
        jdbcTemplate.update("UPDATE evento.inscricoes SET criado_em = ? WHERE evento_id = ? AND email = ?",
                Timestamp.from(Instant.parse("2030-01-01T02:30:00Z")), UUID.fromString(eventoId),
                "formula.csv@exemplo.com");

        MvcResult resultado = mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes/exportacao")
                        .cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"inscritos-" + endereco + ".csv\""))
                .andReturn();
        String csv = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(csv).startsWith("\uFEFF\"Nome\";\"Sobrenome\";\"E-mail\";\"Modalidade\";\"Data da inscrição\"\r\n");
        assertThat(csv).endsWith("\r\n");
        assertThat(csv).contains("\"primeiro.csv@exemplo.com\";\"Ouvinte\";\"30/12/2029 23:30\"");
        assertThat(csv).contains("\"'=1+1\";\"Teste\";\"formula.csv@exemplo.com\";\"Ouvinte\";\"31/12/2029 23:30\"");
        assertThat(csv.indexOf("primeiro.csv")).isLessThan(csv.indexOf("formula.csv"));
    }

    @Test
    void csvSemInscritosTrazSoOCabecalhoEConvidadoBaixaENaoMembroRecebe404() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);

        MvcResult resultado = mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes/exportacao")
                        .cookie(convidadoAceito(eventoId)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(resultado.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo("\uFEFF\"Nome\";\"Sobrenome\";\"E-mail\";\"Modalidade\";\"Data da inscrição\"\r\n");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/inscricoes/exportacao").cookie(organizador()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void consultaComTokenDevolveSoAquelaInscricao() throws Exception {
        Cookie organizador = organizador();
        String endereco = enderecoUnico();
        String eventoId = eventoPublicadoComInscricoesAbertas(organizador, endereco);
        String modalidadeId = criarModalidade(eventoId, organizador, "{\"nome\":\"Ouvinte\",\"tipo\":\"GRATUITA\","
                + "\"quantidade\":10,\"ordem\":1,\"ativa\":true}");
        inscrever(endereco, modalidadeId, "ana.consulta@exemplo.com").andExpect(status().isCreated());
        inscrever(endereco, modalidadeId, "bia.consulta@exemplo.com").andExpect(status().isCreated());

        Csrf csrf = obterCsrf();
        consultar(csrf, tokenDaInscricao(eventoId, "ana.consulta@exemplo.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.consulta@exemplo.com"))
                .andExpect(jsonPath("$.situacao").value("CONFIRMADA"))
                .andExpect(jsonPath("$.modalidadeNome").value("Ouvinte"))
                .andExpect(jsonPath("$.cobrado").value(false))
                .andExpect(jsonPath("$.primeiroNome").value("Nome"))
                .andExpect(jsonPath("$.sobrenome").value("Sobrenome"))
                .andExpect(jsonPath("$.evento.enderecoSite").value(endereco))
                .andExpect(jsonPath("$.evento.status").value("PUBLICADO"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenSemente").doesNotExist())
                .andExpect(jsonPath("$.hashToken").doesNotExist());
    }

    @Test
    void consultaComTokenDesconhecidoEhNaoEncontrado() throws Exception {
        Csrf csrf = obterCsrf();
        consultar(csrf, "token-que-nao-existe")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void consultaSemCsrfEhRecusada() throws Exception {
        mockMvc.perform(post("/api/v1/inscricoes/consulta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"qualquer\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultaSemTokenEhErroDeValidacao() throws Exception {
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/inscricoes/consulta")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    private org.springframework.test.web.servlet.ResultActions consultar(Csrf csrf, String token) throws Exception {
        return mockMvc.perform(post("/api/v1/inscricoes/consulta")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    /** Token bruto só existe fora do banco: recalculado a partir da semente gravada, como o e-mail faz. */
    private String tokenDaInscricao(String eventoId, String email) {
        String semente = jdbcTemplate.queryForObject(
                "SELECT token_semente FROM evento.inscricoes WHERE evento_id = ? AND email = ?", String.class,
                UUID.fromString(eventoId), email);
        return TokenInscricao.tokenDe(tokenSegredo, semente);
    }

    private int contarInscricoesComEnvio(String eventoId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.inscricoes WHERE evento_id = ? AND email_enviado_em IS NOT NULL",
                Integer.class, UUID.fromString(eventoId));
    }

    private static void aguardar(BooleanSupplier condicao) throws InterruptedException {
        long limite = System.currentTimeMillis() + 5000;
        while (!condicao.getAsBoolean()) {
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError("Condicao nao atendida no prazo");
            }
            Thread.sleep(50);
        }
    }

    private org.springframework.test.web.servlet.ResultActions inscrever(String endereco, String modalidadeId,
                                                                         String email) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/site/" + endereco + "/inscricoes")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoInscricao(modalidadeId, "Nome", "Sobrenome", email, true)));
    }

    private String eventoPublicadoComInscricoesAbertas(Cookie organizador, String endereco) throws Exception {
        String eventoId = criarEvento(organizador);
        Csrf csrf = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enderecoSite\":\"" + endereco + "\"}"))
                .andExpect(status().isOk());
        UUID id = UUID.fromString(eventoId);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO', publicado_em = now() WHERE id = ?", id);
        jdbcTemplate.update("INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES (?, ?)",
                endereco, id);
        Instant agora = Instant.now();
        definirPeriodo(eventoId, agora.minus(Duration.ofDays(1)), agora.plus(Duration.ofDays(10)));
        return eventoId;
    }

    private void definirPeriodo(String eventoId, Instant inicio, Instant termino) {
        jdbcTemplate.update("UPDATE evento.eventos SET inscricao_inicio_utc = ?, inscricao_termino_utc = ?, "
                        + "inscricao_prorrogacao_utc = NULL WHERE id = ?",
                Timestamp.from(inicio), Timestamp.from(termino), UUID.fromString(eventoId));
    }

    private String criarModalidade(String eventoId, Cookie organizador, String corpo) throws Exception {
        Csrf csrf = obterCsrf();
        var resultado = mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private static String corpoInscricao(String modalidadeId, String nome, String sobrenome, String email,
                                         boolean aceite) {
        return "{\"modalidadeId\":\"" + modalidadeId + "\",\"primeiroNome\":\"" + nome
                + "\",\"sobrenome\":\"" + sobrenome + "\",\"email\":\"" + email
                + "\",\"aceitePrivacidade\":" + aceite + "}";
    }

    private Cookie organizador() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "inscricao-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Org', 'Teste', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, 'ORGANIZADOR')",
                usuarioId);
        return entrar(email);
    }

    /** Usuário com convite ACEITO no evento: acesso de convidado (SPEC-RN-01). */
    private Cookie convidadoAceito(String eventoId) throws Exception {
        UUID usuarioId = UUID.randomUUID();
        String email = "convidado-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Con', 'Vidado', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, 'ORGANIZADOR')",
                usuarioId);
        jdbcTemplate.update(
                "INSERT INTO evento.convites_organizador (id, evento_id, email, usuario_id, situacao, hash_token, "
                        + "convidado_em, enviado_em, expira_em, aceito_em) "
                        + "VALUES (?, ?, ?, ?, 'ACEITO', ?, now(), now(), now() + interval '7 days', now())",
                UUID.randomUUID(), UUID.fromString(eventoId), email, usuarioId,
                UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        return entrar(email);
    }

    private Cookie entrar(String email) throws Exception {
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
                        .content("{\"nome\":\"Congresso Inscrição\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private static String enderecoUnico() {
        return "insc-" + UUID.randomUUID().toString().substring(0, 12);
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
