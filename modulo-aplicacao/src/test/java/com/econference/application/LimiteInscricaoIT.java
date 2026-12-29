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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contador de inscri\u00e7\u00f5es por IP (SPEC-RN-29, SPEC-API-31). Usa contexto proprio, descartado ao fim,
 * porque o contador em memoria e compartilhado pelo contexto e nao pode vazar para outros testes.
 */
@SpringBootTest(classes = EConferenceApplication.class, properties = "econference.teste.contexto=limite-inscricao")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LimiteInscricaoIT {

    private static final String URL = "/api/v1/site/limite-inscricao/inscricoes";
    private static final String CORPO_MAL_FORMADO_CAMPO = "{\"modalidadeId\":\"" + UUID.randomUUID()
            + "\",\"primeiroNome\":\"Ana\",\"sobrenome\":\"Lima\",\"email\":\"nao-e-email\","
            + "\"aceitePrivacidade\":true}";

    @MockitoBean
    private PortaNotificacaoEmail portaNotificacaoEmail;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void cemTentativasBemFormadasContamEA101aEBloqueadaMesmoComXForwardedForDiferente() throws Exception {
        Csrf csrf = obterCsrf();

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post(URL)
                            .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                            .contentType(MediaType.APPLICATION_JSON).content("{"))
                    .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(429));
        }

        for (int i = 0; i < 100; i++) {
            mockMvc.perform(post(URL)
                            .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                            .contentType(MediaType.APPLICATION_JSON).content(CORPO_MAL_FORMADO_CAMPO))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("ERRO_VALIDACAO"));
        }

        mockMvc.perform(post(URL)
                        .header("X-XSRF-TOKEN", csrf.token()).cookie(csrf.cookie())
                        .header("X-Forwarded-For", "203.0.113.7")
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO_MAL_FORMADO_CAMPO))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.codigo").value("LIMITE_TENTATIVAS_EXCEDIDO"));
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
