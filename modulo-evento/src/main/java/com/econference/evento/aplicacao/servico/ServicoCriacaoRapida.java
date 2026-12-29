package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriacaoRapida;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaCriacaoContaOrganizador;
import com.econference.utilitario.contrato.PortaCriacaoContaOrganizador.ContaCriada;
import com.econference.utilitario.contrato.PortaEmissaoSessao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoCriacaoRapida implements CasoUsoCriacaoRapida {

    private final PortaCriacaoContaOrganizador portaContaOrganizador;
    private final PortaEmissaoSessao portaEmissaoSessao;
    private final PortaRepositorioEvento repositorioEvento;
    private final Clock relogio;

    @Override
    @Transactional
    public ResultadoCriacaoRapida criar(ComandoCriacaoRapida comando) {
        String email = comando.email().toLowerCase(Locale.ROOT);
        ContaCriada conta = portaContaOrganizador.criarContaOrganizador(comando.primeiroNome(), comando.sobrenome(),
                email, comando.senha());
        ResponseCookie cookie = portaEmissaoSessao.emitirSessao(conta.usuarioId());
        Evento evento = repositorioEvento.salvar(
                Evento.novoRascunho(conta.usuarioId(), comando.nomeEvento(), comando.tipo(), null));
        log.info("evento.rascunho.criado origem=CRIACAO_RAPIDA eventoId={} instante={}",
                evento.getId(), Instant.now(relogio));
        return new ResultadoCriacaoRapida(conta, evento, cookie);
    }
}
