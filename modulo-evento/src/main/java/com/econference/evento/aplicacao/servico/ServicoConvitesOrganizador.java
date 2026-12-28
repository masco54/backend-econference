package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioAuditoriaEquipe;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.AcaoAuditoriaEquipe;
import com.econference.evento.dominio.AuditoriaEquipe;
import com.econference.evento.dominio.ConviteOrganizador;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.SituacaoConviteExibida;
import com.econference.evento.dominio.StatusEvento;
import com.econference.evento.dominio.TokenConvite;
import com.econference.utilitario.contrato.PortaContaConvidado;
import com.econference.utilitario.contrato.PortaEmissaoSessao;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario;
import com.econference.utilitario.excecao.AcessoNegadoExcecao;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServicoConvitesOrganizador implements CasoUsoConvitesOrganizador {

    private static final String CONVITE_INVALIDO = "CONVITE_INVALIDO";
    private static final String MENSAGEM_CONVITE_INVALIDO = "Este convite não é mais válido";

    private final PortaRepositorioConviteOrganizador repositorioConvite;
    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioAuditoriaEquipe repositorioAuditoria;
    private final PortaContaConvidado portaConta;
    private final PortaEmissaoSessao portaEmissaoSessao;
    private final PortaIdentidadeUsuario identidadeUsuario;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public ConsultaConvite consultar(String token) {
        Instant agora = Instant.now(relogio);
        ConviteOrganizador convite = repositorioConvite.buscarPorHashToken(TokenConvite.hashDe(token))
                .orElseThrow(this::conviteInvalido);
        Evento evento = repositorioEvento.buscarPorId(convite.getEventoId()).orElseThrow(this::conviteInvalido);
        SituacaoConviteExibida situacao = convite.situacaoEm(agora, encerrado(evento));
        if (situacao != SituacaoConviteExibida.PENDENTE && situacao != SituacaoConviteExibida.ACEITO) {
            throw conviteInvalido();
        }
        return new ConsultaConvite(evento.getNome(), convite.getEmail(), situacao.name(),
                convite.getExpiraEm(), portaConta.existeContaPorEmail(convite.getEmail()));
    }

    @Override
    @Transactional
    public ResultadoAtivacao ativar(ComandoAtivacao comando) {
        ConviteOrganizador convite = repositorioConvite.buscarPorHashToken(TokenConvite.hashDe(comando.token()))
                .orElseThrow(this::conviteInvalido);
        Evento evento = repositorioEvento.buscarPorIdComBloqueio(convite.getEventoId())
                .orElseThrow(this::conviteInvalido);
        Instant agora = Instant.now(relogio);

        SituacaoConviteExibida situacao = convite.situacaoEm(agora, encerrado(evento));
        if (situacao == SituacaoConviteExibida.ACEITO) {
            throw new ConflitoNegocioExcecao("CONVITE_JA_ACEITO", "Este convite já foi aceito");
        }
        if (situacao != SituacaoConviteExibida.PENDENTE) {
            throw conviteInvalido();
        }
        if (portaConta.existeContaPorEmail(convite.getEmail())) {
            throw new ConflitoNegocioExcecao("EMAIL_JA_CADASTRADO", "Este e-mail já possui conta");
        }

        UUID usuarioId = portaConta.criarContaParticipante(
                convite.getEmail(), comando.primeiroNome(), comando.sobrenome(), comando.senha());
        ResponseCookie cookie = portaEmissaoSessao.emitirSessao(usuarioId);
        convite.aceitar(usuarioId, agora);
        repositorioConvite.salvar(convite);
        repositorioAuditoria.registrar(AuditoriaEquipe.registrar(
                evento.getId(), convite.getId(), usuarioId, AcaoAuditoriaEquipe.ACEITO, convite.getEmail(), agora));
        log.info("convite_aceito eventoId={} conviteId={} usuarioId={}", evento.getId(), convite.getId(), usuarioId);

        return new ResultadoAtivacao(evento.getId(), usuarioId, comando.primeiroNome(), comando.sobrenome(),
                convite.getEmail(), true, Set.of("PARTICIPANTE"), cookie);
    }

    /** Aceite por quem já tem conta: o convite só vale para a conta do mesmo e-mail (sem diferenciar maiúsculas). */
    @Override
    @Transactional
    public ResultadoAceite aceitarLogado(UUID usuarioId, String token) {
        ConviteOrganizador convite = repositorioConvite.buscarPorHashToken(TokenConvite.hashDe(token))
                .orElseThrow(this::conviteInvalido);
        Evento evento = repositorioEvento.buscarPorIdComBloqueio(convite.getEventoId())
                .orElseThrow(this::conviteInvalido);
        Instant agora = Instant.now(relogio);

        SituacaoConviteExibida situacao = convite.situacaoEm(agora, encerrado(evento));
        if (situacao == SituacaoConviteExibida.ACEITO) {
            throw new ConflitoNegocioExcecao("CONVITE_JA_ACEITO", "Este convite já foi aceito");
        }
        if (situacao != SituacaoConviteExibida.PENDENTE) {
            throw conviteInvalido();
        }
        String emailUsuario = identidadeUsuario.findById(usuarioId)
                .map(PortaIdentidadeUsuario.IdentidadeUsuario::email)
                .orElseThrow(this::conviteInvalido);
        if (!convite.getEmail().equalsIgnoreCase(emailUsuario)) {
            throw new AcessoNegadoExcecao("CONVITE_OUTRO_EMAIL",
                    "Este convite foi enviado para outro e-mail");
        }

        convite.aceitar(usuarioId, agora);
        repositorioConvite.salvar(convite);
        repositorioAuditoria.registrar(AuditoriaEquipe.registrar(
                evento.getId(), convite.getId(), usuarioId, AcaoAuditoriaEquipe.ACEITO, convite.getEmail(), agora));
        log.info("convite_aceito eventoId={} conviteId={} usuarioId={}", evento.getId(), convite.getId(), usuarioId);
        return new ResultadoAceite(evento.getId(), evento.getNome());
    }

    private boolean encerrado(Evento evento) {
        return evento.getStatus() == StatusEvento.ENCERRADO;
    }

    private ErroRequisicaoExcecao conviteInvalido() {
        return new ErroRequisicaoExcecao(CONVITE_INVALIDO, MENSAGEM_CONVITE_INVALIDO, null);
    }
}
