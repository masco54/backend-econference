package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoEncerramentoAutomatico {

    private final PortaRepositorioEvento repositorioEvento;
    private final TransactionTemplate transacao;
    private final Clock relogio;

    @Scheduled(cron = "${app.evento.encerramento.cron:0 */15 * * * *}")
    public void encerrarVencidos() {
        Instant agora = Instant.now(relogio);
        List<UUID> vencidos = repositorioEvento.listarIdsPublicadosVencidos(agora);
        int encerrados = 0;
        for (UUID eventoId : vencidos) {
            try {
                Boolean encerrado = transacao.execute(status ->
                        repositorioEvento.encerrarSePublicado(eventoId, agora));
                if (Boolean.TRUE.equals(encerrado)) {
                    encerrados++;
                }
            } catch (RuntimeException ex) {
                log.error("evento.encerramento.falha eventoId={}", eventoId, ex);
            }
        }
        log.info("evento.encerramento.automatico quantidade={}", encerrados);
    }
}
