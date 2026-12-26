package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicoEncerramentoAutomaticoTest {

    private static final Instant INSTANTE = Instant.parse("2026-06-10T15:00:00Z");

    @Test
    void encerraComOInstanteDoRelogioNaConsultaENaAtualizacao() {
        PortaRepositorioEvento repositorio = mock(PortaRepositorioEvento.class);
        TransactionTemplate transacao = mock(TransactionTemplate.class);
        when(transacao.execute(any())).thenAnswer(invocacao ->
                invocacao.<TransactionCallback<Object>>getArgument(0).doInTransaction(null));
        Clock relogio = Clock.fixed(INSTANTE, ZoneOffset.UTC);
        UUID eventoId = UUID.randomUUID();
        when(repositorio.listarIdsPublicadosVencidos(INSTANTE)).thenReturn(List.of(eventoId));
        when(repositorio.encerrarSePublicado(eventoId, INSTANTE)).thenReturn(true);

        new ServicoEncerramentoAutomatico(repositorio, transacao, relogio).encerrarVencidos();

        verify(repositorio).listarIdsPublicadosVencidos(eq(INSTANTE));
        verify(repositorio).encerrarSePublicado(eq(eventoId), eq(INSTANTE));
    }
}
