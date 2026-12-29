package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.utilitario.contrato.PortaNotificacaoEmail;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailPreparationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EConferenceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcessoEquipeEventoIT {

    @MockitoBean
    private PortaNotificacaoEmail portaNotificacaoEmail;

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
    void detalheDoEvento_informaPapelNoEventoDoPrincipalEDoConvidado() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papelNoEvento").value("PRINCIPAL"));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papelNoEvento").value("CONVIDADO"));
    }

    @Test
    void administrador_naoGanhaAcessoAoEventoDeOutroOrganizador() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        Cookie administrador = usuarioComPapel("ADMINISTRADOR");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(administrador))
                .andExpect(status().isNotFound());
    }

    @Test
    void convidar_criaPendente_comEmailNormalizado_auditaEGuardaSoOHash() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);

        convidar(eventoId, organizador, "Ana.Nova@Exemplo.COM")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana.nova@exemplo.com"))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.token").doesNotExist());

        String hash = jdbcTemplate.queryForObject(
                "SELECT hash_token FROM evento.convites_organizador WHERE evento_id = ? AND email = ?",
                String.class, UUID.fromString(eventoId), "ana.nova@exemplo.com");
        assertThat(hash).matches("[0-9a-f]{64}");
        Integer auditorias = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.auditoria_equipe WHERE evento_id = ? AND acao = 'CONVIDADO'",
                Integer.class, UUID.fromString(eventoId));
        assertThat(auditorias).isEqualTo(1);
    }

    @Test
    void convidar_comConviteAtivo_retorna409CONVITE_JA_ATIVO() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "pendente@exemplo.com").andExpect(status().isCreated());
        convidar(eventoId, organizador, "pendente@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_JA_ATIVO"));

        UUID aceitoId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, aceitoId, "ACEITO");
        convidar(eventoId, organizador, emailDo(aceitoId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_JA_ATIVO"));
    }

    @Test
    void convidar_proprioEmailDoPrincipal_retorna409() throws Exception {
        UUID organizadorId = criarUsuario("ORGANIZADOR");
        Cookie organizador = entrar(emailDo(organizadorId));
        String eventoId = criarEvento(organizador);

        convidar(eventoId, organizador, emailDo(organizadorId).toUpperCase())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_PROPRIO_EMAIL"));
    }

    @Test
    void convidar_eventoEncerrado_retorna409() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        convidar(eventoId, organizador, "tarde@exemplo.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
    }

    @Test
    void convidar_revogadoOuExpirado_reaproveitaOMesmoConvite() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        UUID revogadoId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, revogadoId, "REVOGADO");
        String conviteRevogado = conviteIdDe(eventoId, emailDo(revogadoId));

        convidar(eventoId, organizador, emailDo(revogadoId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conviteId").value(conviteRevogado))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.revogadoEm").doesNotExist());

        jdbcTemplate.update("UPDATE evento.convites_organizador SET expira_em = now() - interval '1 day' "
                + "WHERE id = ?", UUID.fromString(conviteRevogado));
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/equipe").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[?(@.conviteId == '" + conviteRevogado + "')].situacao")
                        .value("EXPIRADO"));

        convidar(eventoId, organizador, emailDo(revogadoId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conviteId").value(conviteRevogado))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"));
    }

    @Test
    void equipe_listagemEConviteSaoRestritosAoPrincipal() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");

        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/equipe").cookie(organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].situacao").value("ACEITO"));
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/equipe").cookie(convidado))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
        convidar(eventoId, convidado, "outro@exemplo.com")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));

        Cookie estranho = usuarioComPapel("ORGANIZADOR");
        mockMvc.perform(get("/api/v1/eventos/" + eventoId + "/equipe").cookie(estranho))
                .andExpect(status().isNotFound());
        convidar(eventoId, estranho, "outro@exemplo.com").andExpect(status().isNotFound());
    }

    @Test
    void convidar_emailInvalido_retorna400() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);

        convidar(eventoId, organizador, "nao-e-email")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
    }

    @Test
    void convite_disparaEnvioDeEmailComTokenAposCommit() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);

        convidar(eventoId, organizador, "Envio.Equipe@Exemplo.COM").andExpect(status().isCreated());

        verify(portaNotificacaoEmail, timeout(5000)).enviarConviteEquipe(eq("envio.equipe@exemplo.com"), anyString());
    }

    @Test
    void falhaNoEnvioDeEmail_mantemConviteEEnviadoEm() throws Exception {
        doThrow(new MailPreparationException("smtp indisponivel"))
                .when(portaNotificacaoEmail).enviarConviteEquipe(anyString(), anyString());
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);

        convidar(eventoId, organizador, "falha.equipe@exemplo.com").andExpect(status().isCreated());

        verify(portaNotificacaoEmail, timeout(5000)).enviarConviteEquipe(eq("falha.equipe@exemplo.com"), anyString());
        Integer convites = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM evento.convites_organizador "
                + "WHERE evento_id = ? AND email = ? AND enviado_em IS NOT NULL",
                Integer.class, UUID.fromString(eventoId), "falha.equipe@exemplo.com");
        assertThat(convites).isEqualTo(1);
    }

    @Test
    void reenvio_renovaTokenEPrazo_enviaEmailEAuditaREENVIADO() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "reenvio@exemplo.com").andExpect(status().isCreated());
        String conviteId = conviteIdDe(eventoId, "reenvio@exemplo.com");
        String hashAntigo = hashDo(conviteId);

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/reenvio")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk());

        assertThat(hashDo(conviteId)).isNotEqualTo(hashAntigo);
        verify(portaNotificacaoEmail, timeout(5000).times(2))
                .enviarConviteEquipe(eq("reenvio@exemplo.com"), anyString());
        Integer reenvios = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.auditoria_equipe WHERE evento_id = ? AND acao = 'REENVIADO'",
                Integer.class, UUID.fromString(eventoId));
        assertThat(reenvios).isEqualTo(1);
    }

    @Test
    void reenvio_expirado_voltaAPendente_eAceitoOuRevogadoNaoPodeSerReenviado() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "expirado@exemplo.com").andExpect(status().isCreated());
        String expiradoId = conviteIdDe(eventoId, "expirado@exemplo.com");
        jdbcTemplate.update("UPDATE evento.convites_organizador SET expira_em = now() - interval '1 day' WHERE id = ?",
                UUID.fromString(expiradoId));

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + expiradoId + "/reenvio")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("PENDENTE"));

        UUID aceitoId = criarUsuario("ORGANIZADOR");
        semearConvite(eventoId, aceitoId, "ACEITO");
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteIdDe(eventoId, emailDo(aceitoId)) + "/reenvio")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_SITUACAO_INVALIDA"));
    }

    @Test
    void reenvio_emEventoEncerrado_retorna409EVENTO_ENCERRADO() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "encerrado@exemplo.com").andExpect(status().isCreated());
        String conviteId = conviteIdDe(eventoId, "encerrado@exemplo.com");
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/reenvio")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EVENTO_ENCERRADO"));
    }

    @Test
    void revogacao_aceito_retorna404AoConvidado_contaPermanece_eNaoPodeRevogarDeNovo() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");
        String conviteId = conviteIdDe(eventoId, emailDo(convidadoId));
        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado)).andExpect(status().isOk());

        String senhaAntes = jdbcTemplate.queryForObject(
                "SELECT hash_senha FROM autenticacao.usuarios WHERE id = ?", String.class, convidadoId);
        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/revogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("REVOGADO"));

        mockMvc.perform(get("/api/v1/eventos/" + eventoId).cookie(convidado)).andExpect(status().isNotFound());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT hash_senha FROM autenticacao.usuarios WHERE id = ?", String.class, convidadoId))
                .isEqualTo(senhaAntes);
        Integer revogacoes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.auditoria_equipe WHERE evento_id = ? AND acao = 'REVOGADO'",
                Integer.class, UUID.fromString(eventoId));
        assertThat(revogacoes).isEqualTo(1);

        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/revogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_SITUACAO_INVALIDA"));
    }

    @Test
    void revogacao_pendente_permitidaMesmoEmEventoEncerrado() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "revogar@exemplo.com").andExpect(status().isCreated());
        String conviteId = conviteIdDe(eventoId, "revogar@exemplo.com");
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/revogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), organizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("REVOGADO"));
    }

    @Test
    void reenviarERevogar_somenteOPrincipal() throws Exception {
        Cookie organizador = organizadorComEvento();
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "restrito@exemplo.com").andExpect(status().isCreated());
        String conviteId = conviteIdDe(eventoId, "restrito@exemplo.com");
        UUID convidadoId = criarUsuario("ORGANIZADOR");
        Cookie convidado = entrar(emailDo(convidadoId));
        semearConvite(eventoId, convidadoId, "ACEITO");

        Csrf csrf = obterCsrf();
        mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/revogacao")
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), convidado))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void consulta_convitePendente_informaSituacaoEPossuiContaSemCaixa() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "consulta.caixa@exemplo.com").andExpect(status().isCreated());
        String token = tokenEnviado("consulta.caixa@exemplo.com");

        consultarConvite(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeEvento").value("Congresso de Testes"))
                .andExpect(jsonPath("$.email").value("consulta.caixa@exemplo.com"))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.possuiConta").value(false));

        jdbcTemplate.update("INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, "
                + "email_verificado) VALUES (?, 'Ana', 'Silva', 'Consulta.Caixa@Exemplo.COM', ?, TRUE)",
                UUID.randomUUID(), passwordEncoder.encode(SENHA));
        consultarConvite(token).andExpect(status().isOk()).andExpect(jsonPath("$.possuiConta").value(true));
    }

    @Test
    void consulta_tokenDesconhecidoRevogadoOuEventoEncerrado_retorna400CONVITE_INVALIDO() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "revogado.consulta@exemplo.com").andExpect(status().isCreated());
        String token = tokenEnviado("revogado.consulta@exemplo.com");
        revogarConvite(eventoId, conviteIdDe(eventoId, "revogado.consulta@exemplo.com"), organizador)
                .andExpect(status().isOk());

        consultarConvite("token-que-nao-existe").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONVITE_INVALIDO"));
        consultarConvite(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONVITE_INVALIDO"));
    }

    @Test
    void consulta_semCsrf_retorna403() throws Exception {
        mockMvc.perform(post("/api/v1/convites/consulta")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"qualquer\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ativacao_criaParticipanteVerificado_aceitaConvite_eEventoAparece() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "novo.participante@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);

        var resultado = ativarConvite(token, "Maria", "Souza", SENHA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventoId").value(eventoId))
                .andExpect(jsonPath("$.usuario.email").value(email))
                .andExpect(jsonPath("$.usuario.emailVerificado").value(true))
                .andExpect(jsonPath("$.usuario.papeis[0]").value("PARTICIPANTE"))
                .andReturn();
        Cookie sessao = resultado.getResponse().getCookie("auth_token");
        assertThat(sessao).isNotNull();

        Integer papeis = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM autenticacao.papeis_usuario p "
                + "JOIN autenticacao.usuarios u ON u.id = p.usuario_id WHERE u.email = ? AND p.papel = 'ORGANIZADOR'",
                Integer.class, email);
        assertThat(papeis).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT situacao FROM evento.convites_organizador WHERE evento_id = ? "
                + "AND email = ?", String.class, UUID.fromString(eventoId), email)).isEqualTo("ACEITO");

        mockMvc.perform(get("/api/v1/eventos").cookie(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].id").value(eventoId));

        ativarConvite(token, "Maria", "Souza", SENHA)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_JA_ACEITO"));
    }

    @Test
    void ativacao_emailComContaEmQualquerCaixa_retorna409EMAIL_JA_CADASTRADO() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        convidar(eventoId, organizador, "ja.tem.conta@exemplo.com").andExpect(status().isCreated());
        String token = tokenEnviado("ja.tem.conta@exemplo.com");
        jdbcTemplate.update("INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, "
                + "email_verificado) VALUES (?, 'Ana', 'Silva', 'Ja.Tem.Conta@Exemplo.COM', ?, TRUE)",
                UUID.randomUUID(), passwordEncoder.encode(SENHA));

        ativarConvite(token, "Maria", "Souza", SENHA)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_JA_CADASTRADO"));
        assertThat(jdbcTemplate.queryForObject("SELECT situacao FROM evento.convites_organizador WHERE evento_id = ? "
                + "AND email = ?", String.class, UUID.fromString(eventoId), "ja.tem.conta@exemplo.com"))
                .isEqualTo("PENDENTE");
    }

    @Test
    void ativacao_eventoEncerrado_retorna400ECriaConta() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "tarde.demais@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        consultarConvite(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONVITE_INVALIDO"));
        ativarConvite(token, "Maria", "Souza", SENHA)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONVITE_INVALIDO"));
        Integer contas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM autenticacao.usuarios WHERE email = ?", Integer.class, email);
        assertThat(contas).isZero();
    }

    @Test
    void ativacao_dadosInvalidos_retorna400ERRO_VALIDACAO() throws Exception {
        ativarConvite("qualquer-token", "M", "Souza", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.detalhes.primeiroNome").exists())
                .andExpect(jsonPath("$.detalhes.senha").exists());
    }

    @Test
    void aceite_mesmoEmailSemDiferenciarCaixa_retorna200_vinculaSoAoEvento_eAudita() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "convidado.aceite@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);
        Cookie convidado = entrarComoParticipante("Convidado.Aceite@Exemplo.com");

        aceitarConvite(token, convidado)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventoId").value(eventoId))
                .andExpect(jsonPath("$.nomeEvento").isString());

        assertThat(jdbcTemplate.queryForObject("SELECT situacao FROM evento.convites_organizador WHERE evento_id = ? "
                + "AND email = ?", String.class, UUID.fromString(eventoId), email)).isEqualTo("ACEITO");
        Integer papelOrganizador = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM autenticacao.papeis_usuario p "
                + "JOIN autenticacao.usuarios u ON u.id = p.usuario_id WHERE LOWER(u.email) = ? AND p.papel = 'ORGANIZADOR'",
                Integer.class, "convidado.aceite@exemplo.com");
        assertThat(papelOrganizador).isZero();
        Integer auditoria = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM evento.auditoria_equipe WHERE evento_id = ? AND acao = 'ACEITO'",
                Integer.class, UUID.fromString(eventoId));
        assertThat(auditoria).isEqualTo(1);
    }

    @Test
    void aceite_porOutraConta_retorna403CONVITE_OUTRO_EMAIL_eConviteSeguePendente() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "dono.convite@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);
        Cookie outra = entrarComoParticipante("outra.pessoa@exemplo.com");

        aceitarConvite(token, outra)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CONVITE_OUTRO_EMAIL"));

        assertThat(jdbcTemplate.queryForObject("SELECT situacao FROM evento.convites_organizador WHERE evento_id = ? "
                + "AND email = ?", String.class, UUID.fromString(eventoId), email)).isEqualTo("PENDENTE");
    }

    @Test
    void aceite_conviteJaAceito_retorna409CONVITE_JA_ACEITO() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "repetido.aceite@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);
        Cookie convidado = entrarComoParticipante(email);
        aceitarConvite(token, convidado).andExpect(status().isOk());

        aceitarConvite(token, convidado)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONVITE_JA_ACEITO"));
    }

    @Test
    void aceite_eventoEncerrado_retorna400CONVITE_INVALIDO() throws Exception {
        Cookie organizador = usuarioComPapel("ORGANIZADOR");
        String eventoId = criarEvento(organizador);
        String email = "tarde.demais.aceite@exemplo.com";
        convidar(eventoId, organizador, email).andExpect(status().isCreated());
        String token = tokenEnviado(email);
        Cookie convidado = entrarComoParticipante(email);
        jdbcTemplate.update("UPDATE evento.eventos SET status = 'ENCERRADO', encerrado_em = now() WHERE id = ?",
                UUID.fromString(eventoId));

        aceitarConvite(token, convidado)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CONVITE_INVALIDO"));
        assertThat(jdbcTemplate.queryForObject("SELECT situacao FROM evento.convites_organizador WHERE evento_id = ? "
                + "AND email = ?", String.class, UUID.fromString(eventoId), email)).isEqualTo("PENDENTE");
    }

    private ResultActions aceitarConvite(String token, Cookie cookie) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/convites/aceite")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    private Cookie entrarComoParticipante(String email) throws Exception {
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, primeiro_nome, sobrenome, email, hash_senha, email_verificado) "
                        + "VALUES (?, 'Beto', 'Lima', ?, ?, TRUE)",
                UUID.randomUUID(), email, passwordEncoder.encode(SENHA));
        jdbcTemplate.update("INSERT INTO autenticacao.papeis_usuario (usuario_id, papel) "
                + "SELECT id, 'PARTICIPANTE' FROM autenticacao.usuarios WHERE email = ?", email);
        return entrar(email);
    }

    private String tokenEnviado(String email) {
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(portaNotificacaoEmail, timeout(5000)).enviarConviteEquipe(eq(email), token.capture());
        return token.getValue();
    }

    private ResultActions consultarConvite(String token) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/convites/consulta")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    private ResultActions ativarConvite(String token, String nome, String sobrenome, String senha) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/convites/ativacao")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"primeiroNome\":\"" + nome
                        + "\",\"sobrenome\":\"" + sobrenome + "\",\"senha\":\"" + senha + "\"}"));
    }

    private ResultActions revogarConvite(String eventoId, String conviteId, Cookie cookie) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites/" + conviteId + "/revogacao")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), cookie));
    }

    private String hashDo(String conviteId) {
        return jdbcTemplate.queryForObject(
                "SELECT hash_token FROM evento.convites_organizador WHERE id = ?", String.class, UUID.fromString(conviteId));
    }

    private Cookie organizadorComEvento() throws Exception {

        return entrar(emailDo(criarUsuario("ORGANIZADOR")));
    }

    private ResultActions convidar(String eventoId, Cookie cookie, String email) throws Exception {
        Csrf csrf = obterCsrf();
        return mockMvc.perform(post("/api/v1/eventos/" + eventoId + "/equipe/convites")
                .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie(), cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"));
    }

    private String conviteIdDe(String eventoId, String email) {
        UUID conviteId = jdbcTemplate.queryForObject(
                "SELECT id FROM evento.convites_organizador WHERE evento_id = ? AND email = ?",
                UUID.class, UUID.fromString(eventoId), email);
        return conviteId.toString();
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
