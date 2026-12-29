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

        ChecklistPublicacao checklist = calcular(evento, true, true);

        assertThat(checklist.completo()).isTrue();
        assertThat(checklist.pendentes()).isEmpty();
        assertThat(codigos(checklist)).doesNotContain("NOME_ORGANIZADOR");
    }

    @Test
    void itemLocalSoExisteParaPresencialOuHibrido() {
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.ONLINE), true, true)))
                .doesNotContain("LOCAL");
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.PRESENCIAL), true, true)))
                .contains("LOCAL");
        assertThat(codigos(calcular(eventoCompleto(FormatoEvento.HIBRIDO), true, true)))
                .contains("LOCAL");
    }

    @Test
    void inicioAnteriorAHojeEmSaoPauloReprovaDataInicio() {
        Evento ontemEmSaoPaulo = eventoCompleto(FormatoEvento.ONLINE);
        ontemEmSaoPaulo.setDataInicioUtc(Instant.parse("2026-06-10T01:00:00Z"));

        Evento hojeEmSaoPaulo = eventoCompleto(FormatoEvento.ONLINE);
        hojeEmSaoPaulo.setDataInicioUtc(Instant.parse("2026-06-10T15:00:00Z"));

        assertThat(pendentes(calcular(ontemEmSaoPaulo, true, true))).contains("DATA_INICIO");
        assertThat(pendentes(calcular(hojeEmSaoPaulo, true, true))).doesNotContain("DATA_INICIO");
    }

    @Test
    void emailNaoVerificadoApareceComoPendencia() {
        ChecklistPublicacao checklist = calcular(eventoCompleto(FormatoEvento.ONLINE), false, true);

        assertThat(checklist.completo()).isFalse();
        assertThat(checklist.pendentes())
                .extracting(ChecklistPublicacao.Item::codigo)
                .containsExactly("EMAIL_VERIFICADO");
    }

    @Test
    void enderecoIndisponivelOuAusenteReprovaEnderecoSite() {
        Evento evento = eventoCompleto(FormatoEvento.ONLINE);

        assertThat(pendentes(ChecklistPublicacao.calcular(evento, true, true, false, AGORA)))
                .containsExactly("ENDERECO_SITE");
        assertThat(pendentes(calcular(evento, true, true))).doesNotContain("ENDERECO_SITE");
    }

    @Test
    void periodoSemTerminoFuturoOuAposDataInicioReprovaPeriodo() {
        Evento semPeriodo = eventoCompleto(FormatoEvento.ONLINE);
        semPeriodo.setInscricaoInicioUtc(null);

        Evento terminoAposInicioEvento = eventoCompleto(FormatoEvento.ONLINE);
        terminoAposInicioEvento.setInscricaoTerminoUtc(Instant.parse("2026-06-25T12:00:00Z"));

        Evento terminoPassado = eventoCompleto(FormatoEvento.ONLINE);
        terminoPassado.setInscricaoTerminoUtc(Instant.parse("2026-06-09T12:00:00Z"));
        terminoPassado.setInscricaoInicioUtc(Instant.parse("2026-06-01T12:00:00Z"));

        assertThat(pendentes(calcular(semPeriodo, true, true))).contains("PERIODO_INSCRICAO");
        assertThat(pendentes(calcular(terminoAposInicioEvento, true, true))).contains("PERIODO_INSCRICAO");
        assertThat(pendentes(calcular(terminoPassado, true, true))).contains("PERIODO_INSCRICAO");
        assertThat(pendentes(calcular(eventoCompleto(FormatoEvento.ONLINE), true, true)))
                .doesNotContain("PERIODO_INSCRICAO");
    }

    private static ChecklistPublicacao calcular(Evento evento, boolean emailVerificado, boolean modalidadeAtiva) {
        return ChecklistPublicacao.calcular(evento, emailVerificado, modalidadeAtiva, true, AGORA);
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
        evento.setInscricaoInicioUtc(Instant.parse("2026-06-01T12:00:00Z"));
        evento.setInscricaoTerminoUtc(Instant.parse("2026-06-15T12:00:00Z"));
        evento.setEnderecoSite("congresso-2026");
        return evento;
    }
}
