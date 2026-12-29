package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoPreviaEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioNoticia;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioPagina;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.SituacaoInscricaoSite;
import com.econference.evento.dominio.SituacaoNoticia;
import com.econference.evento.dominio.SituacaoPagina;
import com.econference.evento.dominio.SitePublico;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoPreviaEvento implements CasoUsoPreviaEvento {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final ServicoAcessoEvento acesso;
    private final PortaRepositorioNoticia repositorioNoticia;
    private final PortaRepositorioPagina repositorioPagina;
    private final PortaRepositorioModalidade repositorioModalidade;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public SitePublico consultar(UUID eventoId) {
        Evento evento = acesso.exigirOrganizador(eventoId);
        SituacaoInscricaoSite situacao = SituacaoInscricaoSite.calcular(
                evento.periodoInscricao(), evento.getStatus(), Instant.now(relogio));
        List<Pagina> paginas = repositorioPagina.listarDoEvento(eventoId).stream()
                .filter(pagina -> pagina.getSituacao() == SituacaoPagina.PUBLICADA)
                .toList();
        return new SitePublico(evento, situacao, paginas);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaNoticias listarNoticias(UUID eventoId, int pagina, int tamanho) {
        acesso.exigirOrganizador(eventoId);
        return repositorioNoticia.listarPublicadasDoEvento(eventoId, Math.max(pagina, 0),
                Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO_PAGINA));
    }

    @Override
    @Transactional(readOnly = true)
    public Noticia obterNoticia(UUID eventoId, UUID noticiaId) {
        acesso.exigirOrganizador(eventoId);
        return repositorioNoticia.buscarDoEvento(eventoId, noticiaId)
                .filter(noticia -> noticia.getSituacao() == SituacaoNoticia.PUBLICADA)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Noticia", noticiaId));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina obterPagina(UUID eventoId, String paginaEndereco) {
        acesso.exigirOrganizador(eventoId);
        return repositorioPagina.buscarPublicadaPorEndereco(eventoId, EnderecoSite.normalizar(paginaEndereco))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Pagina", paginaEndereco));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModalidadeInscricao> listarModalidades(UUID eventoId) {
        acesso.exigirOrganizador(eventoId);
        return repositorioModalidade.listarAtivasDoEvento(eventoId);
    }
}
