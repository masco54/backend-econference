package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodoInscricaoTest {

    private static final Instant AGORA = Instant.parse("2027-01-10T12:00:00Z");
    private static final Instant INICIO_EVENTO = Instant.parse("2027-03-01T09:00:00Z");
    private static final Instant INICIO = Instant.parse("2027-01-20T00:00:00Z");
    private static final Instant TERMINO = Instant.parse("2027-02-20T00:00:00Z");
    private static final Instant PRORROGACAO = Instant.parse("2027-02-25T00:00:00Z");

    @Test
    void terminoIgualAoInicioDoEventoEhAceito() {
        Evento evento = eventoRascunho();

        evento.substituirPeriodoInscricao(new PeriodoInscricao(INICIO, INICIO_EVENTO, null), AGORA);

        assertThat(evento.periodoInscricao().encerramentoEfetivo()).isEqualTo(INICIO_EVENTO);
    }

    @Test
    void terminoDepoisDoInicioDoEventoEhRecusadoPorCampo() {
        Evento evento = eventoRascunho();
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, INICIO_EVENTO.plusSeconds(1), null);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class, ex -> {
                    assertThat(ex.getCodigo()).isEqualTo("PERIODO_INVALIDO");
                    assertThat(ex.getDetalhes()).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
                            .containsKey("termino");
                });
    }

    @Test
    void prorrogacaoNoPassadoEhRecusada() {
        Evento evento = eventoRascunho();
        PeriodoInscricao periodo = new PeriodoInscricao(
                Instant.parse("2027-01-01T00:00:00Z"), Instant.parse("2027-01-05T00:00:00Z"), AGORA);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PRORROGACAO_NO_PASSADO"));
    }

    @Test
    void prorrogacaoSemTerminoEhPeriodoInvalido() {
        Evento evento = eventoRascunho();
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, null, PRORROGACAO);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PERIODO_INVALIDO"));
    }

    @Test
    void periodoSemDataDeInicioDoEventoEhConflito() {
        Evento evento = eventoRascunho();
        evento.setDataInicioUtc(null);
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, TERMINO, null);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ConflitoNegocioExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("EVENTO_SEM_DATA_INICIO"));
    }

    @Test
    void publicadoSemPeriodoAceitaUmaUnicaGravacao() {
        Evento evento = eventoRascunho();
        evento.setStatus(StatusEvento.PUBLICADO);
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, TERMINO, null);
        evento.substituirPeriodoInscricao(periodo, AGORA);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ConflitoNegocioExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("EVENTO_PUBLICADO_IMUTAVEL"));
    }

    @Test
    void publicadoSemTerminoEhPeriodoInvalido() {
        Evento evento = eventoRascunho();
        evento.setStatus(StatusEvento.PUBLICADO);
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, null, null);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PERIODO_INVALIDO"));
    }

    @Test
    void encerradoNaoAlteraPeriodo() {
        Evento evento = eventoRascunho();
        evento.setStatus(StatusEvento.ENCERRADO);
        PeriodoInscricao periodo = new PeriodoInscricao(INICIO, TERMINO, null);

        assertThatThrownBy(() -> evento.substituirPeriodoInscricao(periodo, AGORA))
                .isInstanceOfSatisfying(ConflitoNegocioExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("EVENTO_ENCERRADO"));
    }

    @Test
    void prorrogacaoEmPublicadoNaoPodeSerAntecipada() {
        Evento evento = eventoRascunho();
        evento.substituirPeriodoInscricao(new PeriodoInscricao(INICIO, TERMINO, PRORROGACAO), AGORA);
        evento.setStatus(StatusEvento.PUBLICADO);

        assertThatThrownBy(() -> evento.definirProrrogacao(TERMINO.plusSeconds(60), AGORA))
                .isInstanceOfSatisfying(ConflitoNegocioExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PRORROGACAO_ANTECIPADA"));
    }

    @Test
    void prorrogacaoPodeSerAdiadaEmPublicado() {
        Evento evento = eventoRascunho();
        evento.substituirPeriodoInscricao(new PeriodoInscricao(INICIO, TERMINO, PRORROGACAO), AGORA);
        evento.setStatus(StatusEvento.PUBLICADO);
        Instant adiada = PRORROGACAO.plusSeconds(86400);

        evento.definirProrrogacao(adiada, AGORA);

        assertThat(evento.periodoInscricao().encerramentoEfetivo()).isEqualTo(adiada);
    }

    @Test
    void prorrogacaoSemTerminoGravadoEhPeriodoInvalido() {
        Evento evento = eventoRascunho();

        assertThatThrownBy(() -> evento.definirProrrogacao(PRORROGACAO, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PERIODO_INVALIDO"));
    }

    @Test
    void prorrogacaoNoPassadoEhRecusadaAntesDeAntecipacao() {
        Evento evento = eventoRascunho();
        evento.substituirPeriodoInscricao(new PeriodoInscricao(
                Instant.parse("2027-01-01T00:00:00Z"), Instant.parse("2027-01-05T00:00:00Z"), null), AGORA);

        assertThatThrownBy(() -> evento.definirProrrogacao(AGORA, AGORA))
                .isInstanceOfSatisfying(ErroRequisicaoExcecao.class,
                        ex -> assertThat(ex.getCodigo()).isEqualTo("PRORROGACAO_NO_PASSADO"));
    }

    private static Evento eventoRascunho() {
        Evento evento = Evento.novoRascunho(java.util.UUID.randomUUID(), "Congresso", TipoEvento.CONGRESSO,
                FormatoEvento.ONLINE);
        evento.setDataInicioUtc(INICIO_EVENTO);
        return evento;
    }
}
