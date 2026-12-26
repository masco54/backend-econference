package com.econference.evento.dominio;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistPublicacaoTest {

    private static final Instant AGORA = Instant.parse("2026-06-10T12:00:00Z");

    @Test
    void eventoCompletoEstaProntoParaPublicacao() {
        Evento evento = eventoCompleto(FormatoEvento.ONLINE);

        ChecklistPublicacao checklist = calcular(evento, true, true, true);

        assertThat(checklist.completo()).isTrue();
        assertThat(checklist.pendentes()).isEmpty();
    }

    @Test
    void itemLocalSoExisteParaPresencialOuHibrido() {
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.ONLINE), true, true, true)))
                .doesNotContain("LOCAL");
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.PRESENCIAL), true, true, true)))
                .contains("LOCAL");
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.HIBRIDO), true, true, true)))
                .contains("LOCAL");
    }

    @Test
    void inicioAnteriorAHojeEmSaoPauloReprovaDataInicio() {
        Evento ontemEmSaoPaulo = eventoCompleto(FormatoEvento.ONLINE);
        ontemEmSaoPaulo.setDataInicioUtc(Instant.parse("2026-06-10T01:00:00Z"));

        Evento hojeEmSaoPaulo = eventoCompleto(FormatoEvento.ONLINE);
        hojeEmSaoPaulo.setDataInicioUtc(Instant.parse("2026-06-10T15:00:00Z"));

        assertThat(pendentes(calcular(ontemEmSaoPaulo, true, true, true))).contains("DATA_INICIO");
        assertThat(pendentes(calcular(hojeEmSaoPaulo, true, true, true))).doesNotContain("DATA_INICIO");
    }

    @Test
    void emailNaoVerificadoApareceComoPendencia() {
        ChecklistPublicacao checklist = calcular(eventoCompleto(FormatoEvento.ONLINE), true, false, true);

        assertThat(checklist.completo()).isFalse();
        assertThat(checklist.pendentes())
                .extracting(ChecklistPublicacao.Item::codigo)
                .containsExactly("EMAIL_VERIFICADO");
    }

    private static ChecklistPublicacao calcular(Evento evento, boolean nomeCompleto, boolean emailVerificado,
                                                boolean modalidadeAtiva) {
        return ChecklistPublicacao.calcular(evento, nomeCompleto, emailVerificado, modalidadeAtiva, AGORA);
    }

    private static List<String> codigos(ChecklistPublicacao checklist) {
        return checklist.itens().stream().map(ChecklistPublicacao.Item::codigo).toList();
    }

    private static List<String> pendentes(ChecklistPublicacao checklist) {
        return checklist.pendentes().stream().map(ChecklistPublicacao.Item::codigo).toList();
    }

    private static Evento eventoCompleto(FormatoEvento formato) {
        Evento evento = Evento.novoRascunho(UUID.randomUUID(), "Congresso", TipoEvento.CONGRESSO, formato);
        evento.setTitulo("Congresso Anual");
        evento.setTema("Tecnologia");
        evento.setLogoCaminho("logo.png");
        evento.setDataInicioUtc(Instant.parse("2026-06-20T12:00:00Z"));
        evento.setDataTerminoUtc(Instant.parse("2026-06-21T12:00:00Z"));
        evento.setLocalNome("Centro de Convenções");
        evento.setLocalEndereco("Rua A, 1");
        return evento;
    }
}
