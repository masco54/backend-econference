package com.econference.utilitario.limite;

import com.econference.utilitario.excecao.LimiteTentativasExcedidoExcecao;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Limite de tentativas em memória, por chave, em janela deslizante (SPEC-SEG-08).
 * Reinício zera os contadores (SPEC-RSK-07).
 */
@Component
public class ServicoLimiteTaxa {

    private final Clock relogio;
    private final Map<String, Deque<Instant>> registros = new HashMap<>();

    public ServicoLimiteTaxa(Clock relogio) {
        this.relogio = relogio;
    }

    /**
     * Lança {@link LimiteTentativasExcedidoExcecao} se já houver {@code maximo} registros na janela.
     */
    public synchronized void verificarPermitido(String chave, int maximo, Duration janela) {
        Instant agora = relogio.instant();
        Deque<Instant> recentes = recentes(chave, agora, janela);
        if (recentes.size() >= maximo) {
            Instant liberacao = recentes.peekFirst().plus(janela);
            long millis = Duration.between(agora, liberacao).toMillis();
            long segundos = Math.max(1, (millis + 999) / 1000);
            throw new LimiteTentativasExcedidoExcecao(segundos);
        }
    }

    /**
     * Verifica e registra em uma só operação atômica; a tentativa recusada não é registrada.
     */
    public synchronized void verificarERegistrar(String chave, int maximo, Duration janela) {
        verificarPermitido(chave, maximo, janela);
        registrar(chave, janela);
    }

    public synchronized void registrar(String chave, Duration janela) {
        Instant agora = relogio.instant();
        recentes(chave, agora, janela).addLast(agora);
    }

    private Deque<Instant> recentes(String chave, Instant agora, Duration janela) {
        Deque<Instant> lista = registros.computeIfAbsent(chave, k -> new ArrayDeque<>());
        while (!lista.isEmpty() && !lista.peekFirst().plus(janela).isAfter(agora)) {
            lista.pollFirst();
        }
        return lista;
    }
}
