package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.AcessoNegadoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Decide o acesso ao evento consultando o banco a cada chamada (sem cache e sem claim no JWT).
 * Principal: {@code eventos.organizador_id}. Convidado: convite {@code ACEITO} do evento.
 */
@Service
@RequiredArgsConstructor
public class ServicoAcessoEvento {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioConviteOrganizador repositorioConvite;
    private final PortaUsuarioAtual usuarioAtual;

    public Evento exigirOrganizador(UUID eventoId) {
        return exigirOrganizador(eventoId, false);
    }

    /** Variante para mutações: o evento fica travado até o fim da transação (SPEC-DEC-06). */
    public Evento exigirOrganizadorComBloqueio(UUID eventoId) {
        return exigirOrganizador(eventoId, true);
    }

    public Evento exigirPrincipal(UUID eventoId) {
        return exigirPrincipal(eventoId, false);
    }

    /** Variante para mutações: o evento fica travado até o fim da transação (SPEC-DEC-06). */
    public Evento exigirPrincipalComBloqueio(UUID eventoId) {
        return exigirPrincipal(eventoId, true);
    }

    private Evento exigirOrganizador(UUID eventoId, boolean bloquear) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        Evento evento = buscarEvento(eventoId, bloquear);
        if (ehPrincipal(evento, usuarioId) || repositorioConvite.existeAceitoDoUsuario(eventoId, usuarioId)) {
            return evento;
        }
        throw naoEncontrado(eventoId);
    }

    private Evento exigirPrincipal(UUID eventoId, boolean bloquear) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        Evento evento = buscarEvento(eventoId, bloquear);
        if (ehPrincipal(evento, usuarioId)) {
            return evento;
        }
        if (repositorioConvite.existeAceitoDoUsuario(eventoId, usuarioId)) {
            throw new AcessoNegadoExcecao("Ação exclusiva do organizador principal do evento");
        }
        throw naoEncontrado(eventoId);
    }

    private Evento buscarEvento(UUID eventoId, boolean bloquear) {
        var evento = bloquear
                ? repositorioEvento.buscarPorIdComBloqueio(eventoId)
                : repositorioEvento.buscarPorId(eventoId);
        return evento.orElseThrow(() -> naoEncontrado(eventoId));
    }

    private static boolean ehPrincipal(Evento evento, UUID usuarioId) {
        return evento.getOrganizadorId().equals(usuarioId);
    }

    private static RecursoNaoEncontradoExcecao naoEncontrado(UUID eventoId) {
        return new RecursoNaoEncontradoExcecao("Evento", eventoId);
    }
}
