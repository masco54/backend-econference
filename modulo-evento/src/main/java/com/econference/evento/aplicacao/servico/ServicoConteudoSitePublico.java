package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoConteudoSitePublico;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioNoticia;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioPagina;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.SituacaoNoticia;
import com.econference.evento.dominio.StatusEvento;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoConteudoSitePublico implements CasoUsoConteudoSitePublico {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioNoticia repositorioNoticia;
    private final PortaRepositorioPagina repositorioPagina;
    private final PortaRepositorioModalidade repositorioModalidade;
    private final ServicoAcessoEvento acessoEvento;

    @Override
    @Transactional(readOnly = true)
    public PaginaNoticias listarNoticias(String enderecoInformado, int pagina, int tamanho) {
        Evento evento = resolverEvento(enderecoInformado);
        return repositorioNoticia.listarPublicadasDoEvento(evento.getId(), Math.max(pagina, 0),
                Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO_PAGINA));
    }

    @Override
    @Transactional(readOnly = true)
    public Noticia obterNoticia(String enderecoInformado, UUID noticiaId) {
        Evento evento = resolverEvento(enderecoInformado);
        return repositorioNoticia.buscarDoEvento(evento.getId(), noticiaId)
                .filter(noticia -> noticia.getSituacao() == SituacaoNoticia.PUBLICADA)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Noticia", noticiaId));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina obterPagina(String enderecoInformado, String paginaEndereco) {
        Evento evento = resolverEvento(enderecoInformado);
        return repositorioPagina.buscarPublicadaPorEndereco(evento.getId(),
                        EnderecoSite.normalizar(paginaEndereco))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Pagina", paginaEndereco));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModalidadeInscricao> listarModalidades(String enderecoInformado) {
        Evento evento = resolverEvento(enderecoInformado);
        return repositorioModalidade.listarAtivasDoEvento(evento.getId());
    }

    private Evento resolverEvento(String enderecoInformado) {
        String endereco = EnderecoSite.normalizar(enderecoInformado);
        return repositorioEvento.buscarEventoComEnderecoPublicado(endereco)
                .flatMap(repositorioEvento::buscarPorId)
                .filter(candidato -> candidato.getStatus() != StatusEvento.RASCUNHO)
                .or(() -> acessoEvento.buscarDoOrganizadorPorEnderecoSite(endereco))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Site", enderecoInformado));
    }
}
