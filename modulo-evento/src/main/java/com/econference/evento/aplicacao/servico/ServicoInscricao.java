package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.evento.InscricaoConfirmada;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioInscricao;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.Inscricao;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.PaginaInscricoes;
import com.econference.evento.dominio.SituacaoInscricaoSite;
import com.econference.evento.dominio.StatusEvento;
import com.econference.evento.dominio.TipoModalidade;
import com.econference.evento.dominio.TokenInscricao;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Ordem da SPEC-DEC-05 e SPEC-API-31: perÃ­odo, vaga no evento, e-mail, modalidade e, por fim, o contador. */
@Service
public class ServicoInscricao implements CasoUsoInscricao {

    private static final int TAMANHO_MINIMO_NOME = 2;
    private static final int TAMANHO_MAXIMO_INSCRITOS = 50;

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioModalidade repositorioModalidade;
    private final PortaRepositorioInscricao repositorioInscricao;
    private final ApplicationEventPublisher publicador;
    private final Clock relogio;
    private final ServicoAcessoEvento acessoEvento;
    private final String tokenSegredo;
    private final String versaoPrivacidade;

    public ServicoInscricao(PortaRepositorioEvento repositorioEvento,
                            PortaRepositorioModalidade repositorioModalidade,
                            PortaRepositorioInscricao repositorioInscricao,
                            ApplicationEventPublisher publicador,
                            Clock relogio,
                            ServicoAcessoEvento acessoEvento,
                            @Value("${app.inscricao.token-segredo}") String tokenSegredo,
                            @Value("${app.privacidade.versao:provisoria-1}") String versaoPrivacidade) {
        this.repositorioEvento = repositorioEvento;
        this.repositorioModalidade = repositorioModalidade;
        this.repositorioInscricao = repositorioInscricao;
        this.publicador = publicador;
        this.relogio = relogio;
        this.acessoEvento = acessoEvento;
        this.tokenSegredo = tokenSegredo;
        this.versaoPrivacidade = versaoPrivacidade;
    }

    @Override
    @Transactional
    public Resultado inscrever(String enderecoInformado, ComandoInscricao comando) {
        String endereco = EnderecoSite.normalizar(enderecoInformado);
        Evento evento = repositorioEvento.buscarEventoComEnderecoPublicado(endereco)
                .flatMap(repositorioEvento::buscarPorIdComBloqueioCompartilhado)
                .filter(candidato -> candidato.getStatus() != StatusEvento.RASCUNHO)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Site", enderecoInformado));
        UUID eventoId = evento.getId();

        Instant agora = Instant.now(relogio);
        SituacaoInscricaoSite situacao = SituacaoInscricaoSite.calcular(
                evento.periodoInscricao(), evento.getStatus(), agora);
        if (situacao == SituacaoInscricaoSite.NAO_CONFIGURADAS || situacao == SituacaoInscricaoSite.NAO_ABERTAS) {
            throw new ConflitoNegocioExcecao("INSCRICOES_NAO_ABERTAS", "As inscriÃ§Ãµes ainda nÃ£o estÃ£o abertas");
        }
        if (situacao == SituacaoInscricaoSite.ENCERRADAS) {
            throw new ConflitoNegocioExcecao("INSCRICOES_ENCERRADAS", "As inscriÃ§Ãµes estÃ£o encerradas");
        }

        String nome = validarNome(comando.primeiroNome());
        String sobrenome = validarNome(comando.sobrenome());
        String email = comando.email().trim().toLowerCase(Locale.ROOT);
        if (!comando.aceitePrivacidade()) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "O aceite da polÃ­tica de privacidade Ã© obrigatÃ³rio", null);
        }

        List<ModalidadeInscricao> ativas = repositorioModalidade.listarAtivasDoEvento(eventoId);
        if (ativas.isEmpty()) {
            throw modalidadeIndisponivel();
        }
        if (ativas.stream().noneMatch(modalidade -> modalidade.getVagasOcupadas() < modalidade.getQuantidade())) {
            throw modalidadeEsgotada();
        }
        Optional<Inscricao> existente = repositorioInscricao.buscarPorEmailNoEvento(eventoId, email);
        if (existente.isPresent()) {
            return reenviarLinkExistente(evento, existente.get());
        }

        ModalidadeInscricao modalidade = repositorioModalidade.buscarDoEvento(comando.modalidadeId(), eventoId)
                .filter(ModalidadeInscricao::isAtiva)
                .orElseThrow(ServicoInscricao::modalidadeIndisponivel);
        if (!repositorioModalidade.reservarVaga(modalidade.getId(), eventoId)) {
            return repositorioInscricao.buscarPorEmailNoEvento(eventoId, email)
                    .map(outra -> reenviarLinkExistente(evento, outra))
                    .orElseThrow(ServicoInscricao::modalidadeEsgotada);
        }

        TokenInscricao token = TokenInscricao.gerar(tokenSegredo);
        Inscricao inscricao = Inscricao.confirmar(eventoId, modalidade, nome, sobrenome, email, agora,
                versaoPrivacidade, token);
        try {
            inscricao = repositorioInscricao.salvarConfirmando(inscricao);
        } catch (DataIntegrityViolationException e) {
            throw emailJaInscrito();
        }

        publicador.publishEvent(new InscricaoConfirmada(inscricao.getId(), eventoId, modalidade.getId(),
                email, nome, inscricao.getTokenSemente(), evento.getTitulo(), modalidade.getNome(),
                modalidade.getTipo() == TipoModalidade.PAGA, evento.getDataInicioUtc(),
                evento.getDataTerminoUtc()));
        return new Resultado(inscricao, modalidade, false);
    }

    @Override
    @Transactional(readOnly = true)
    public Detalhe consultar(String token) {
        Inscricao inscricao = repositorioInscricao.buscarPorHashToken(TokenInscricao.hashDe(token))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Inscrição", "token"));
        Evento evento = repositorioEvento.buscarPorId(inscricao.getEventoId())
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Inscrição", "token"));
        ModalidadeInscricao modalidade = repositorioModalidade
                .buscarDoEvento(inscricao.getModalidadeId(), evento.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Inscrição", "token"));
        return new Detalhe(inscricao, modalidade, evento);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaInscritos listarInscritos(UUID eventoId, int pagina, int tamanho) {
        acessoEvento.exigirOrganizador(eventoId);
        PaginaInscricoes resultado = repositorioInscricao.listarDoEvento(eventoId, Math.max(pagina, 0),
                Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO_INSCRITOS));
        List<InscritoResumo> itens = comNomeDaModalidade(eventoId, resultado.itens());
        return new PaginaInscritos(itens, resultado.pagina(), resultado.tamanho(), resultado.totalItens(),
                resultado.totalPaginas());
    }

    @Override
    @Transactional(readOnly = true)
    public Exportacao exportarInscritos(UUID eventoId) {
        Evento evento = acessoEvento.exigirOrganizador(eventoId);
        return new Exportacao(evento, comNomeDaModalidade(eventoId,
                repositorioInscricao.listarTodosDoEvento(eventoId)));
    }

    private List<InscritoResumo> comNomeDaModalidade(UUID eventoId, List<Inscricao> inscricoes) {
        Map<UUID, String> nomesModalidades = repositorioModalidade.listarDoEvento(eventoId).stream()
                .collect(Collectors.toMap(ModalidadeInscricao::getId, ModalidadeInscricao::getNome));
        return inscricoes.stream()
                .map(inscricao -> new InscritoResumo(inscricao,
                        nomesModalidades.getOrDefault(inscricao.getModalidadeId(), "")))
                .toList();
    }

    /**
     * Reenvia o link da inscricao ja existente. Nao grava nada: a resposta 409 e montada pelo controlador,
     * depois do commit, para que o ouvinte AFTER_COMMIT dispare (SPEC-ERR-12).
     */
    private Resultado reenviarLinkExistente(Evento evento, Inscricao existente) {
        ModalidadeInscricao modalidade = repositorioModalidade.buscarDoEvento(existente.getModalidadeId(), evento.getId())
                .orElseThrow(ServicoInscricao::emailJaInscrito);
        publicador.publishEvent(new InscricaoConfirmada(existente.getId(), evento.getId(), modalidade.getId(),
                existente.getEmail(), existente.getPrimeiroNome(), existente.getTokenSemente(), evento.getTitulo(),
                modalidade.getNome(), modalidade.getTipo() == TipoModalidade.PAGA, evento.getDataInicioUtc(),
                evento.getDataTerminoUtc()));
        return new Resultado(existente, modalidade, true);
    }

    private static String validarNome(String nome) {
        String limpo = nome.trim();
        if (limpo.length() < TAMANHO_MINIMO_NOME) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "Nome deve ter de 2 a 50 caracteres", null);
        }
        return limpo;
    }

    private static ConflitoNegocioExcecao emailJaInscrito() {
        return new ConflitoNegocioExcecao("EMAIL_JA_INSCRITO", "Este e-mail jÃ¡ estÃ¡ inscrito neste evento");
    }

    private static ConflitoNegocioExcecao modalidadeEsgotada() {
        return new ConflitoNegocioExcecao("MODALIDADE_ESGOTADA", "NÃ£o hÃ¡ vagas disponÃ­veis");
    }

    private static ConflitoNegocioExcecao modalidadeIndisponivel() {
        return new ConflitoNegocioExcecao("MODALIDADE_INDISPONIVEL", "Modalidade indisponÃ­vel para inscriÃ§Ã£o");
    }
}
