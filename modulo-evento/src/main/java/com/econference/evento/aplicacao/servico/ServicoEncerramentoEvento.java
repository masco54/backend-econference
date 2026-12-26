package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoEncerrarEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoEncerramentoEvento implements CasoUsoEncerrarEvento {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaUsuarioAtual usuarioAtual;
    private final Clock relogio;

    @Override
    @Transactional
    public Evento encerrar(UUID eventoId) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        Evento evento = repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
        evento.verificarEncerravel();

        Instant agora = Instant.now(relogio);
        if (!repositorioEvento.encerrarSePublicado(eventoId, agora)) {
            repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                    .ifPresent(Evento::verificarEncerravel);
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "Somente evento publicado pode ser encerrado");
        }
        log.info("evento.encerrado eventoId={} instante={}", eventoId, agora);
        return repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
    }
}
