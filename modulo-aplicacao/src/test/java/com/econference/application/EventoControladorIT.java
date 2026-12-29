package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.evento.aplicacao.servico.ServicoEncerramentoAutomatico;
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
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventoControladorIT {

    private static final String SENHA = "Senha@1234";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
    private static final String CORPO_VALIDO = "{\"nome\":\"Congresso de Testes\",\"tipo\":\"CONGRESSO\",\"formato\":\"ONLINE\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ServicoEncerramentoAutomatico servicoEncerramentoAutomatico;

    @Value("${app.evento.logo.diretorio}")
    private String diretorioLogo;

    @Test
    void criarRascunho_comoOrganizador_retorna201ComoRascunho() throws Exception {
        Cookie jwt = usuarioComPapel("ORGANIZADOR");
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.nome").value("Congresso de Testes"))
                .andExpect(jsonPath("$.titulo").value("Congresso de Testes"))
                .andExpect(jsonPath("$.tipo").value("CONGRESSO"))
                .andExpect(jsonPath("$.formato").value("ONLINE"))
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andExpect(jsonPath("$.logoUrl").doesNotExist());
    }

    @Test
    void criarRascunho_comTipoInvalido_retorna400ErroValidacao() throws Exception {
        Cookie jwt = usuarioComPapel("ORGANIZADOR");
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso de Testes\",\"tipo\":\"FEIRA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void criarRascunho_comoParticipante_retorna403AcessoNegado() throws Exception {
        Cookie jwt = usuarioComPapel("PARTICIPANTE");
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_VALIDO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void criarRascunho_semAutenticacao_retorna401() throws Exception {
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarMeusEventos_retornaApenasEventosDoOrganizadorComPaginacao() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie outroOrganizador = usuarioComPapel("ORGANIZADOR");
        criarEvento(organizador);
        criarEvento(organizador);
        criarEvento(outroOrganizador);

        mockMvc.perform(get("/api/v1/eventos").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanho").value(20))
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.totalPaginas").value(1));
    }

    @Test
    void listarMeusEventos_comTamanhoAcimaDoMaximo_retorna400() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");

        mockMvc.perform(get("/api/v1/eventos?tamanho=51").cookie(organizador))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void obterMeuEvento_deOutroOrganizadorOuAdministrador_retorna404() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie outroOrganizador = usuarioComPapel("ORGANIZADOR");
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");
        String eventoId = criarEvento(organizador);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventoId));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(outroOrganizador))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(administrador))
                .andExpect(status().isNotFound());
    }

    @Test
    void eventoDeOutroOrganizador_retorna404EmAtualizacaoPublicacaoEEncerramento() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie outroOrganizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), outroOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Invasao\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), outroOrganizador))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/encerramento")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), outroOrganizador))
                .andExpect(status().isNotFound());

        assertThat(statusDoEvento(eventoId)).isEqualTo("RASCUNHO");
    }

    @Test
    void atualizarEvento_substituiConfiguracaoEGravaDatasEmUtc() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\",\"formato\":\"ONLINE\","
                                + "\"tema\":\"Tema do evento\",\"sigla\":\"CAT\","
                                + "\"dataInicio\":\"2026-12-31T23:30:00-03:00\",\"dataTermino\":\"2027-01-02T10:00:00-03:00\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("XSRF-TOKEN"))
                .andExpect(resultado -> assertThat(resultado.getRequest().getSession(false)).isNull())
                .andExpect(jsonPath("$.nome").value("Congresso Atualizado"))
                .andExpect(jsonPath("$.tipo").value("WORKSHOP"))
                .andExpect(jsonPath("$.sigla").value("CAT"))
                .andExpect(jsonPath("$.dataInicio").value("2027-01-01T02:30:00Z"))
                .andExpect(jsonPath("$.dataTermino").value("2027-01-02T13:00:00Z"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("XSRF-TOKEN"))
                .andExpect(jsonPath("$.tema").doesNotExist())
                .andExpect(jsonPath("$.sigla").doesNotExist())
                .andExpect(jsonPath("$.dataInicio").doesNotExist());

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void atualizarEvento_comRegrasVioladas_retorna400SemGravar() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\",\"tema\":\"curto\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\","
                                + "\"dataInicio\":\"2027-01-02T10:00:00Z\",\"dataTermino\":\"2027-01-02T10:00:00Z\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\",\"formato\":\"PRESENCIAL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(organizador))
                .andExpect(jsonPath("$.nome").value("Congresso de Testes"));
    }

    @Test
    void atualizarEvento_publicadoOuEncerrado_retorna409SemGravar() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String publicadoId = criarEvento(organizador);
        String encerradoId = criarEvento(organizador);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO' WHERE id = ?", UUID.fromString(publicadoId));
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO' WHERE id = ?", UUID.fromString(encerradoId));
        var csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + publicadoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));

        mockMvc.perform(put("/api/v1/eventos/" + encerradoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
    }

    @Test
    void atualizarEvento_deOutroOrganizador_retorna404() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie outroOrganizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), outroOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Atualizado\",\"tipo\":\"WORKSHOP\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void enviarLogo_substituiAnteriorEServePublicamente() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        byte[] png = imagem(PNG, 2048);
        byte[] jpeg = imagem(JPEG, 4096);

        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", png))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").value("/api/v1/eventos/" + eventoId + "/logo"));
        String primeiro = logoGravado(eventoId);

        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "nome-original.exe", "image/jpeg", jpeg))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());

        String substituto = logoGravado(eventoId);
        assertThat(substituto).matches("[0-9a-f\\-]{36}\\.jpg").isNotEqualTo(primeiro);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/logo"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(content().bytes(jpeg));
    }

    @Test
    void enviarLogo_comConteudoQueNaoEImagem_retorna400LogoTipoInvalido() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        byte[] executavel = new byte[]{'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0, 4, 0, 0, 0};

        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "virus.png", "image/png", executavel))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("LOGO_TIPO_INVALIDO"));
    }

    @Test
    void enviarLogo_acimaDe10Mb_retorna413() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        byte[] grande = imagem(PNG, 10 * 1024 * 1024 + 100 * 1024);

        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "grande.png", "image/png", grande))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.codigo").value("LOGO_TAMANHO_EXCEDIDO"));
    }

    @Test
    void enviarLogo_publicadoOuEncerrado_retorna409() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String publicadoId = criarEvento(organizador);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO' WHERE id = ?", UUID.fromString(publicadoId));
        var csrf = obterCsrf();

        mockMvc.perform(multipart("/api/v1/eventos/" + publicadoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", imagem(PNG, 64)))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));
        assertThat(logoGravado(publicadoId)).isNull();
    }

    @Test
    void criarModalidade_precoInconsistenteComOTipo_retorna400() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", "10.00", 50, 1, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Estudante", "PAGA", null, 50, 1, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Sem vagas", "GRATUITA", null, 0, 1, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void criarModalidadePaga_precoSomadoComCentavos_gravaTrintaCentavos() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Estudante", "PAGA", "0.30", 20, 1, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.preco").value(0.30));

        String precoGravado = jdbcTemplate.queryForObject(
                "SELECT preco::text FROM evento.modalidades_inscricao WHERE evento_id = ?",
                String.class, UUID.fromString(eventoId));
        assertThat(precoGravado).isEqualTo("0.30");
    }

    @Test
    void listarModalidades_ordenaPorOrdem() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        criarModalidadeAtiva(organizador, csrf, eventoId, "Segunda", 2);
        criarModalidadeAtiva(organizador, csrf, eventoId, "Primeira", 1);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/modalidades").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Primeira"))
                .andExpect(jsonPath("$[1].nome").value("Segunda"));
    }

    @Test
    void atualizarModalidade_emRascunho_podeDesativar() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        String modalidadeId = criarModalidadeAtiva(organizador, csrf, eventoId, "Ouvinte", 1);

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/modalidades/" + modalidadeId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 50, 1, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false));
    }

    @Test
    void modalidades_deOutroOrganizador_retorna404() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie outroOrganizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), outroOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 50, 1, true)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void modalidades_publicadoSoPermiteNovaAtivaEAumentoDeQuantidade() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        String modalidadeId = criarModalidadeAtiva(organizador, csrf, eventoId, "Ouvinte", 1);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO' WHERE id = ?", UUID.fromString(eventoId));

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Nova", "GRATUITA", null, 10, 2, false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/modalidades/" + modalidadeId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 10, 1, true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_PUBLICADO_IMUTAVEL"));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/modalidades/" + modalidadeId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 80, 1, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidade").value(80));
    }

    @Test
    void modalidades_publicadoPermiteAlternarAtivaSemAlterarOutrosCampos() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        String modalidadeId = criarModalidadeAtiva(organizador, csrf, eventoId, "Ouvinte", 1);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'PUBLICADO' WHERE id = ?", UUID.fromString(eventoId));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/modalidades/" + modalidadeId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 50, 1, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false))
                .andExpect(jsonPath("$.vagasOcupadas").value(0));

        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/modalidades/" + modalidadeId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 50, 1, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(true));
    }

    @Test
    void modalidades_encerrado_retorna409() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO' WHERE id = ?", UUID.fromString(eventoId));

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson("Ouvinte", "GRATUITA", null, 50, 1, true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
    }

    @Test
    void checklist_rascunhoIncompleto_listaItensComSituacao() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/checklist").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completo").value(false))
                .andExpect(jsonPath("$.itens[0].codigo").value("LOGO"))
                .andExpect(jsonPath("$.itens[0].concluido").value(false));
    }

    @Test
    void publicar_incompleto_retorna409ComPendenciasEMantemRascunho() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CHECKLIST_INCOMPLETO"))
                .andExpect(jsonPath("$.detalhes[0].codigo").value("LOGO"))
                .andExpect(jsonPath("$.detalhes[0].concluido").value(false));

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
        assertThat(status).isEqualTo("RASCUNHO");
    }

    @Test
    void publicar_completo_retorna200ERepublicarRetorna409() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = prepararEventoCompleto(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/checklist").cookie(organizador))
                .andExpect(jsonPath("$.completo").value(true));

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLICADO"))
                .andExpect(jsonPath("$.publicadoEm").isNotEmpty());

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TRANSICAO_INVALIDA"));
    }

    @Test
    void publicacoesParalelasDoMesmoEndereco_umPublicaOutroRecebe409EPermaneceRascunho() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String primeiro = prepararEventoCompleto(organizador);
        String segundo = prepararEventoCompleto(organizador);
        var csrf = obterCsrf();
        String endereco = "corrida-" + UUID.randomUUID();
        for (String id : List.of(primeiro, segundo)) {
            mockMvc.perform(put("/api/v1/eventos/" + id + "/site")
                            .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"enderecoSite\":\"" + endereco + "\"}"))
                    .andExpect(status().isOk());
        }

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<MvcResult>> futuros = new ArrayList<>();
            for (String id : List.of(primeiro, segundo)) {
                futuros.add(executor.submit(() -> {
                    largada.await();
                    return mockMvc.perform(post("/api/v1/eventos/" + id + "/publicacao")
                                    .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                            .andReturn();
                }));
            }
            largada.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<MvcResult> futuro : futuros) {
                MvcResult resultado = futuro.get(60, TimeUnit.SECONDS);
                statuses.add(resultado.getResponse().getStatus());
                if (resultado.getResponse().getStatus() == 409) {
                    String codigo = JsonPath.read(resultado.getResponse().getContentAsString(), "$.codigo");
                    assertThat(codigo).isIn("ENDERECO_INDISPONIVEL", "CHECKLIST_INCOMPLETO");
                }
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        } finally {
            executor.shutdownNow();
        }

        Integer publicados = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.eventos WHERE id IN (?, ?) AND status = 'PUBLICADO'",
                Integer.class, UUID.fromString(primeiro), UUID.fromString(segundo));
        Integer rascunhos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.eventos WHERE id IN (?, ?) AND status = 'RASCUNHO'",
                Integer.class, UUID.fromString(primeiro), UUID.fromString(segundo));
        assertThat(publicados).isEqualTo(1);
        assertThat(rascunhos).isEqualTo(1);
    }

    @Test
    void publicar_comEmailNaoVerificado_retorna409ComEmailVerificadoPendente() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = prepararEventoCompleto(organizador);
        jdbcTemplate.update("UPDATE autenticacao.usuarios SET email_verificado = FALSE "
                + "WHERE id = (SELECT organizador_id FROM evento.eventos WHERE id = ?)", UUID.fromString(eventoId));
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CHECKLIST_INCOMPLETO"))
                .andExpect(jsonPath("$.detalhes[0].codigo").value("EMAIL_VERIFICADO"));
    }

    @Test
    void encerrar_rascunho_retorna409TransicaoInvalida() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/encerramento")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TRANSICAO_INVALIDA"));
    }

    @Test
    void encerrarPublicado_retorna200_eDepoisBloqueiaEscritasComEventoEncerrado() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = prepararEventoCompleto(organizador);
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/encerramento")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENCERRADO"))
                .andExpect(jsonPath("$.encerradoEm").isNotEmpty());

        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Outro nome\",\"tipo\":\"WORKSHOP\",\"formato\":\"ONLINE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/encerramento")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
    }

    @Test
    void tarefaAutomatica_encerraSomentePublicadoComTerminoPassado() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String vencido = prepararEventoCompleto(organizador);
        String vigente = prepararEventoCompleto(organizador);
        var csrf = obterCsrf();
        for (String id : new String[] {vencido, vigente}) {
            mockMvc.perform(post("/api/v1/eventos/" + id + "/publicacao")
                            .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                    .andExpect(status().isOk());
        }
        jdbcTemplate.update("UPDATE evento.eventos SET data_termino_utc = '2020-01-02T10:00:00Z' WHERE id = ?",
                UUID.fromString(vencido));

        servicoEncerramentoAutomatico.encerrarVencidos();
        servicoEncerramentoAutomatico.encerrarVencidos();

        assertThat(statusDoEvento(vencido)).isEqualTo("ENCERRADO");
        assertThat(statusDoEvento(vigente)).isEqualTo("PUBLICADO");
    }

    @Test
    void administracao_comoOrganizador_retorna403() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");

        mockMvc.perform(get("/api/v1/eventos/administracao/rascunhos-vencidos").cookie(organizador))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

        var csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + criarEvento(organizador))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isForbidden());
    }

    @Test
    void listarRascunhosVencidos_trazSomenteRascunhosComTrintaDiasOuMaisMaisAntigosPrimeiro() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");
        String maisAntigo = criarEvento(organizador);
        String vencido = criarEvento(organizador);
        String recente = criarEvento(organizador);
        recuarCriacao(maisAntigo, 45);
        recuarCriacao(vencido, 31);

        var resultado = mockMvc.perform(get("/api/v1/eventos/administracao/rascunhos-vencidos")
                        .cookie(administrador))
                .andExpect(status().isOk())
                .andReturn();
        List<String> ids = JsonPath.read(resultado.getResponse().getContentAsString(), "$.itens[*].id");

        assertThat(ids).doesNotContain(recente);
        assertThat(ids.indexOf(maisAntigo)).isNotNegative();
        assertThat(ids.indexOf(vencido)).isGreaterThan(ids.indexOf(maisAntigo));
    }

    @Test
    void excluirRascunho_comMenosDeTrintaDias_retorna409RascunhoNaoVencido() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");
        String recente = criarEvento(organizador);
        recuarCriacao(recente, 29);

        var csrf = obterCsrf();
        mockMvc.perform(delete("/api/v1/eventos/" + recente)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), administrador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RASCUNHO_NAO_VENCIDO"));
        assertThat(statusDoEvento(recente)).isEqualTo("RASCUNHO");
    }

    @Test
    void excluirRascunhoVencido_removeEventoModalidadesELogo_retorna204() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", imagem(PNG, 64)))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());
        criarModalidadeAtiva(organizador, csrf, eventoId, "Ouvinte", 1);
        String logo = logoGravado(eventoId);
        Path arquivoLogo = Path.of(diretorioLogo).toAbsolutePath().normalize().resolve(logo);
        assertThat(Files.exists(arquivoLogo)).isTrue();
        recuarCriacao(eventoId, 40);

        mockMvc.perform(delete("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), administrador))
                .andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.eventos WHERE id = ?", Integer.class, UUID.fromString(eventoId))).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.modalidades_inscricao WHERE evento_id = ?", Integer.class, UUID.fromString(eventoId)))
                .isZero();
        assertThat(Files.exists(arquivoLogo)).isFalse();
    }

    @Test
    void excluirEventoPublicado_retorna409TransicaoInvalida() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");
        String publicado = prepararEventoCompleto(organizador);
        var csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + publicado + "/publicacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());
        recuarCriacao(publicado, 40);

        mockMvc.perform(delete("/api/v1/eventos/" + publicado)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), administrador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("TRANSICAO_INVALIDA"));
        assertThat(statusDoEvento(publicado)).isEqualTo("PUBLICADO");
    }

    private void recuarCriacao(String eventoId, int dias) {
        jdbcTemplate.update("UPDATE evento.eventos SET criado_em = now() - (? * interval '1 day') WHERE id = ?",
                dias, UUID.fromString(eventoId));
    }

    private String statusDoEvento(String eventoId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
    }

    private String prepararEventoCompleto(Cookie organizador) throws Exception {
        String eventoId = criarEvento(organizador);
        var csrf = obterCsrf();
        mockMvc.perform(put("/api/v1/eventos/" + eventoId)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Congresso Completo\",\"titulo\":\"Congresso Completo\",\"tipo\":\"WORKSHOP\","
                                + "\"formato\":\"ONLINE\",\"tema\":\"Tema do evento\","
                                + "\"dataInicio\":\"2030-06-01T10:00:00Z\",\"dataTermino\":\"2030-06-02T10:00:00Z\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/site")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enderecoSite\":\"completo-" + eventoId + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/eventos/" + eventoId + "/periodo-inscricao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inicio\":\"2029-01-10T00:00:00Z\",\"termino\":\"2029-05-20T00:00:00Z\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(multipart("/api/v1/eventos/" + eventoId + "/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", imagem(PNG, 2048)))
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());
        criarModalidadeAtiva(organizador, csrf, eventoId, "Ouvinte", 1);
        return eventoId;
    }

    private String criarModalidadeAtiva(Cookie organizador, Csrf csrf, String eventoId, String nome, int ordem) throws Exception {
        var resultado = mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/modalidades")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(modalidadeJson(nome, "GRATUITA", null, 50, ordem, true)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private static String modalidadeJson(String nome, String tipo, String preco, int quantidade, int ordem, boolean ativa) {
        String precoJson = preco == null ? "null" : preco;
        return "{\"nome\":\"" + nome + "\",\"tipo\":\"" + tipo + "\",\"preco\":" + precoJson
                + ",\"quantidade\":" + quantidade + ",\"ordem\":" + ordem + ",\"ativa\":" + ativa + "}";
    }

    private static byte[] imagem(byte[] assinatura, int tamanho) {
        byte[] conteudo = new byte[tamanho];
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        return conteudo;
    }

    private String logoGravado(String eventoId) {
        return jdbcTemplate.queryForObject(
                "SELECT logo_caminho FROM evento.eventos WHERE id = ?", String.class, UUID.fromString(eventoId));
    }

    private String criarEvento(Cookie jwt) throws Exception {
        var csrf = obterCsrf();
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
        String email = "evento-" + usuarioId + "@econference.test";
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Ana', 'Silva', ?, ?, TRUE)",
                usuarioId, email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update(
                "INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) VALUES (?, ?)",
                usuarioId, papel);

        var csrf = obterCsrf();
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
