package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoAdministrarRascunhosEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ImagemSite;
import com.econference.evento.dominio.PaginaEventos;
import com.econference.evento.dominio.StatusEvento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoAdministracaoRascunhos implements CasoUsoAdministrarRascunhosEvento {

    static final Duration ANTIGUIDADE_MINIMA = Duration.ofDays(30);

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioImagemSite repositorioImagem;
    private final PortaUsuarioAtual usuarioAtual;
    private final ServicoArmazenamentoLogo armazenamentoLogo;
    private final ServicoArmazenamentoImagem armazenamentoImagem;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public PaginaEventos listarRascunhosVencidos(int pagina, int tamanho) {
        return repositorioEvento.listarRascunhosCriadosAntesDe(limite(), pagina, tamanho);
    }

    @Override
    @Transactional
    public void excluirRascunhoVencido(UUID eventoId) {
        Instant limite = limite();
        Evento evento = repositorioEvento.buscarPorId(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
        if (evento.getStatus() != StatusEvento.RASCUNHO) {
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "Somente rascunho pode ser excluído pelo administrador");
        }
        if (evento.getCriadoEm().isAfter(limite)) {
            throw new ConflitoNegocioExcecao("RASCUNHO_NAO_VENCIDO",
                    "Somente rascunho com 30 dias ou mais pode ser excluído");
        }

        String logo = evento.getLogoCaminho();
        List<String> imagens = repositorioImagem.listarDoEvento(eventoId).stream()
                .map(ImagemSite::getArquivo).toList();
        if (!repositorioEvento.excluirSeRascunhoCriadoAntesDe(eventoId, limite)) {
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "O evento foi alterado durante a exclusão e não pode mais ser excluído");
        }
        armazenamentoLogo.remover(logo);
        imagens.forEach(armazenamentoImagem::remover);
        log.info("evento.rascunho.excluido eventoId={} administradorId={}",
                eventoId, usuarioAtual.obterUsuarioAtual().id());
    }

    private Instant limite() {
        return Instant.now(relogio).minus(ANTIGUIDADE_MINIMA);
    }
}
