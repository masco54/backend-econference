package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.evento.ConviteEquipeCriado;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarEquipe;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioAuditoriaEquipe;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.dominio.AcaoAuditoriaEquipe;
import com.econference.evento.dominio.AuditoriaEquipe;
import com.econference.evento.dominio.ConviteEquipe;
import com.econference.evento.dominio.ConviteOrganizador;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.SituacaoConviteExibida;
import com.econference.evento.dominio.StatusEvento;
import com.econference.evento.dominio.TokenConvite;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServicoEquipe implements CasoUsoGerenciarEquipe {

    private final ServicoAcessoEvento acessoEvento;
    private final PortaRepositorioConviteOrganizador repositorioConvite;
    private final PortaRepositorioAuditoriaEquipe repositorioAuditoria;
    private final PortaIdentidadeUsuario identidadeUsuario;
    private final PortaUsuarioAtual usuarioAtual;
    private final ApplicationEventPublisher publicador;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public List<ConviteEquipe> listar(UUID eventoId) {
        Evento evento = acessoEvento.exigirPrincipal(eventoId);
        Instant agora = Instant.now(relogio);
        boolean encerrado = evento.getStatus() == StatusEvento.ENCERRADO;
        return repositorioConvite.listarDoEvento(eventoId).stream()
                .map(convite -> paraVisao(convite, agora, encerrado))
                .toList();
    }

    @Override
    @Transactional
    public ConviteEquipe convidar(UUID eventoId, String emailInformado) {
        Evento evento = acessoEvento.exigirPrincipalComBloqueio(eventoId);
        UUID atorId = usuarioAtual.obterUsuarioAtual().id();
        String email = emailInformado.trim().toLowerCase(Locale.ROOT);
        Instant agora = Instant.now(relogio);

        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new ConflitoNegocioExcecao("EVENTO_ENCERRADO", "Evento encerrado não aceita novos convites");
        }
        if (emailDoPrincipal(evento).filter(email::equalsIgnoreCase).isPresent()) {
            throw new ConflitoNegocioExcecao("CONVITE_PROPRIO_EMAIL", "O organizador principal não pode se convidar");
        }

        TokenConvite token = TokenConvite.gerar();
        ConviteOrganizador convite = repositorioConvite.buscarPorEventoEEmail(eventoId, email)
                .map(existente -> reaproveitar(existente, token, agora))
                .orElseGet(() -> ConviteOrganizador.novo(eventoId, email, token.hash(), agora));
        convite = repositorioConvite.salvar(convite);

        repositorioAuditoria.registrar(AuditoriaEquipe.registrar(
                eventoId, convite.getId(), atorId, AcaoAuditoriaEquipe.CONVIDADO, email, agora));
        publicador.publishEvent(new ConviteEquipeCriado(eventoId, convite.getId(), email, token.valor(), convite.getExpiraEm()));
        log.info("convite.equipe.criado eventoId={} conviteId={}", eventoId, convite.getId());

        return paraVisao(convite, agora, false);
    }

    @Override
    @Transactional
    public ConviteEquipe reenviar(UUID eventoId, UUID conviteId) {
        Evento evento = acessoEvento.exigirPrincipalComBloqueio(eventoId);
        UUID atorId = usuarioAtual.obterUsuarioAtual().id();
        Instant agora = Instant.now(relogio);

        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new ConflitoNegocioExcecao("EVENTO_ENCERRADO", "Evento encerrado não aceita reenvio de convites");
        }
        ConviteOrganizador convite = buscarConvite(eventoId, conviteId);
        SituacaoConviteExibida situacao = convite.situacaoEm(agora, false);
        if (situacao != SituacaoConviteExibida.PENDENTE && situacao != SituacaoConviteExibida.EXPIRADO) {
            throw new ConflitoNegocioExcecao("CONVITE_SITUACAO_INVALIDA", "Só é possível reenviar convite pendente ou expirado");
        }

        TokenConvite token = TokenConvite.gerar();
        convite.reconvidar(token.hash(), agora);
        convite = repositorioConvite.salvar(convite);

        repositorioAuditoria.registrar(AuditoriaEquipe.registrar(
                eventoId, convite.getId(), atorId, AcaoAuditoriaEquipe.REENVIADO, convite.getEmail(), agora));
        publicador.publishEvent(new ConviteEquipeCriado(eventoId, convite.getId(), convite.getEmail(), token.valor(), convite.getExpiraEm()));

        return paraVisao(convite, agora, false);
    }

    @Override
    @Transactional
    public ConviteEquipe revogar(UUID eventoId, UUID conviteId) {
        Evento evento = acessoEvento.exigirPrincipalComBloqueio(eventoId);
        UUID atorId = usuarioAtual.obterUsuarioAtual().id();
        Instant agora = Instant.now(relogio);

        ConviteOrganizador convite = buscarConvite(eventoId, conviteId);
        boolean encerrado = evento.getStatus() == StatusEvento.ENCERRADO;
        if (convite.situacaoEm(agora, encerrado) == SituacaoConviteExibida.REVOGADO) {
            throw new ConflitoNegocioExcecao("CONVITE_SITUACAO_INVALIDA", "Convite já está revogado");
        }
        convite.revogar(agora);
        convite = repositorioConvite.salvar(convite);

        repositorioAuditoria.registrar(AuditoriaEquipe.registrar(
                eventoId, convite.getId(), atorId, AcaoAuditoriaEquipe.REVOGADO, convite.getEmail(), agora));
        log.info("convite_revogado eventoId={} conviteId={}", eventoId, convite.getId());

        return paraVisao(convite, agora, encerrado);
    }

    private ConviteOrganizador buscarConvite(UUID eventoId, UUID conviteId) {
        return repositorioConvite.buscarPorEventoEId(eventoId, conviteId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Convite", conviteId));
    }

    private ConviteOrganizador reaproveitar(ConviteOrganizador existente, TokenConvite token, Instant agora) {
        SituacaoConviteExibida situacao = existente.situacaoEm(agora, false);
        if (situacao == SituacaoConviteExibida.PENDENTE || situacao == SituacaoConviteExibida.ACEITO) {
            throw new ConflitoNegocioExcecao("CONVITE_JA_ATIVO", "Já existe convite ativo para este e-mail");
        }
        existente.reconvidar(token.hash(), agora);
        return existente;
    }

    private Optional<String> emailDoPrincipal(Evento evento) {
        return identidadeUsuario.findById(evento.getOrganizadorId())
                .map(PortaIdentidadeUsuario.IdentidadeUsuario::email);
    }

    private static ConviteEquipe paraVisao(ConviteOrganizador convite, Instant agora, boolean eventoEncerrado) {
        return new ConviteEquipe(
                convite.getId(),
                convite.getEmail(),
                convite.situacaoEm(agora, eventoEncerrado),
                convite.getConvidadoEm(),
                convite.getEnviadoEm(),
                convite.getExpiraEm(),
                convite.getAceitoEm(),
                convite.getRevogadoEm());
    }
}
