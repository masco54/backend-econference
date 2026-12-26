package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoConsultarChecklistPublicacao;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoPublicarEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.dominio.ChecklistPublicacao;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario.IdentidadeUsuario;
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
public class ServicoChecklistPublicacao implements CasoUsoConsultarChecklistPublicacao, CasoUsoPublicarEvento {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioModalidade repositorioModalidade;
    private final PortaIdentidadeUsuario identidadeUsuario;
    private final PortaUsuarioAtual usuarioAtual;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public ChecklistPublicacao consultarChecklist(UUID eventoId) {
        Evento evento = buscarEventoDoOrganizador(eventoId);
        return calcularChecklist(evento, Instant.now(relogio));
    }

    @Override
    @Transactional
    public Evento publicar(UUID eventoId) {
        Evento evento = buscarEventoDoOrganizador(eventoId);
        evento.verificarPublicavel();
        Instant agora = Instant.now(relogio);

        ChecklistPublicacao checklist = calcularChecklist(evento, agora);
        if (!checklist.completo()) {
            log.warn("checklist.reprovado eventoId={} pendencias={}", eventoId,
                    checklist.pendentes().stream().map(ChecklistPublicacao.Item::codigo).toList());
            throw new ConflitoNegocioExcecao("CHECKLIST_INCOMPLETO",
                    "O evento não pode ser publicado enquanto o checklist estiver incompleto",
                    checklist.pendentes());
        }

        if (!repositorioEvento.publicarSeRascunho(eventoId, agora)) {
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "Somente evento em rascunho pode ser publicado");
        }
        log.info("evento.publicado eventoId={} instante={}", eventoId, agora);
        return buscarEventoDoOrganizador(eventoId);
    }

    private ChecklistPublicacao calcularChecklist(Evento evento, Instant agora) {
        IdentidadeUsuario organizador = identidadeUsuario.findById(evento.getOrganizadorId())
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Organizador", evento.getOrganizadorId()));
        boolean nomeCompleto = preenchido(organizador.firstName()) && preenchido(organizador.lastName());
        boolean possuiModalidadeAtiva = repositorioModalidade.listarDoEvento(evento.getId()).stream()
                .anyMatch(modalidade -> modalidade.isAtiva());
        return ChecklistPublicacao.calcular(evento, nomeCompleto, organizador.emailVerificado(),
                possuiModalidadeAtiva, agora);
    }

    private Evento buscarEventoDoOrganizador(UUID eventoId) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        return repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
    }

    private static boolean preenchido(String valor) {
        return valor != null && !valor.isBlank();
    }
}
