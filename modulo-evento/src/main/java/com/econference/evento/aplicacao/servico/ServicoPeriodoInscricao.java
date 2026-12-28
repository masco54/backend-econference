package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoPeriodoInscricao;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PeriodoInscricao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoPeriodoInscricao implements CasoUsoPeriodoInscricao {

    private final ServicoAcessoEvento acessoEvento;
    private final PortaRepositorioEvento repositorioEvento;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public Evento consultarPeriodo(UUID eventoId) {
        return acessoEvento.exigirOrganizador(eventoId);
    }

    @Override
    @Transactional
    public Evento substituirPeriodo(UUID eventoId, PeriodoInscricao periodo) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        evento.substituirPeriodoInscricao(periodo, Instant.now(relogio));
        return repositorioEvento.salvar(evento);
    }

    @Override
    @Transactional
    public Evento alterarProrrogacao(UUID eventoId, Instant prorrogacao) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        evento.definirProrrogacao(prorrogacao, Instant.now(relogio));
        return repositorioEvento.salvar(evento);
    }
}
