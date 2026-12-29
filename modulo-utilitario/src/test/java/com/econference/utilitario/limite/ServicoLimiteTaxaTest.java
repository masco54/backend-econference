package com.econference.utilitario.limite;

import com.econference.utilitario.excecao.LimiteTentativasExcedidoExcecao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServicoLimiteTaxaTest {

    private static final Duration JANELA = Duration.ofMinutes(15);

    @Test
    void bloqueiaAposMaximoDeRegistrosERevelaSegundosParaNovaTentativa() {
        RelogioManual relogio = new RelogioManual(Instant.parse("2026-12-26T12:00:00Z"));
        ServicoLimiteTaxa servico = new ServicoLimiteTaxa(relogio);

        for (int i = 0; i < 5; i++) {
            servico.verificarPermitido("ip", 5, JANELA);
            servico.registrar("ip", JANELA);
            relogio.avancar(Duration.ofMinutes(1));
        }

        LimiteTentativasExcedidoExcecao ex = assertThrows(LimiteTentativasExcedidoExcecao.class,
                () -> servico.verificarPermitido("ip", 5, JANELA));
        assertEquals(600, ex.getSegundosParaNovaTentativa());
    }

    @Test
    void liberaQuandoRegistrosSaemDaJanela() {
        RelogioManual relogio = new RelogioManual(Instant.parse("2026-12-26T12:00:00Z"));
        ServicoLimiteTaxa servico = new ServicoLimiteTaxa(relogio);
        servico.registrar("ip", JANELA);
        servico.registrar("ip", JANELA);

        relogio.avancar(Duration.ofMinutes(15));

        assertDoesNotThrow(() -> servico.verificarPermitido("ip", 2, JANELA));
    }

    @Test
    void chavesSaoIndependentes() {
        RelogioManual relogio = new RelogioManual(Instant.parse("2026-12-26T12:00:00Z"));
        ServicoLimiteTaxa servico = new ServicoLimiteTaxa(relogio);
        servico.registrar("ip-a", JANELA);

        assertDoesNotThrow(() -> servico.verificarPermitido("ip-b", 1, JANELA));
    }

    @Test
    void verificarERegistrarBloqueiaSemRegistrarATentativaRecusada() {
        RelogioManual relogio = new RelogioManual(Instant.parse("2026-12-26T12:00:00Z"));
        ServicoLimiteTaxa servico = new ServicoLimiteTaxa(relogio);

        servico.verificarERegistrar("ip", 2, JANELA);
        servico.verificarERegistrar("ip", 2, JANELA);
        assertThrows(LimiteTentativasExcedidoExcecao.class,
                () -> servico.verificarERegistrar("ip", 2, JANELA));

        relogio.avancar(JANELA);
        assertDoesNotThrow(() -> servico.verificarPermitido("ip", 2, JANELA));
    }

    private static final class RelogioManual extends Clock {

        private Instant instante;

        RelogioManual(Instant inicial) {
            this.instante = inicial;
        }

        void avancar(Duration duracao) {
            instante = instante.plus(duracao);
        }

        @Override
        public Instant instant() {
            return instante;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
