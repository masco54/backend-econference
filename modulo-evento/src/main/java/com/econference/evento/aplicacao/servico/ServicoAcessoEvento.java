package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.AcessoNegadoExcecao;
import com.econference.utilitario.excecao.AutenticacaoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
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

    /**
     * Rascunho do site para o organizador ou convidado ACEITO logado (prévia por slug, SPEC-RF-04).
     * Visitante anônimo ou sem vínculo recebe vazio, e o chamador responde 404.
     */
    public Optional<Evento> buscarDoOrganizadorPorEnderecoSite(String endereco) {
        Optional<UUID> usuarioId = usuarioAtualOpcional();
        if (usuarioId.isEmpty()) {
            return Optional.empty();
        }
        return repositorioEvento.listarIdsComEnderecoSite(endereco).stream()
                .map(repositorioEvento::buscarPorId)
                .flatMap(Optional::stream)
                .filter(evento -> ehPrincipal(evento, usuarioId.get())
                        || repositorioConvite.existeAceitoDoUsuario(evento.getId(), usuarioId.get()))
                .findFirst();
    }

    private Optional<UUID> usuarioAtualOpcional() {
        try {
            return Optional.of(usuarioAtual.obterUsuarioAtual().id());
        } catch (AutenticacaoExcecao excecao) {
            return Optional.empty();
        }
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
