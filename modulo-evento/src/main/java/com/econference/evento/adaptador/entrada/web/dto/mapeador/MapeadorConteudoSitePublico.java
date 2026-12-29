package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.DisponibilidadeModalidade;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.ModalidadePublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.NoticiaPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.NoticiaResumoPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaNoticiasPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaPublicaResposta;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class MapeadorConteudoSitePublico {

    public PaginaNoticiasPublicaResposta paraPaginaNoticias(PaginaNoticias resultado) {
        return new PaginaNoticiasPublicaResposta(
                resultado.itens().stream().map(this::paraResumo).toList(),
                resultado.pagina(), resultado.tamanho(), resultado.totalItens(), resultado.totalPaginas());
    }

    public NoticiaPublicaResposta paraNoticia(Noticia noticia) {
        return new NoticiaPublicaResposta(noticia.getId(), noticia.getTitulo(), noticia.getConteudo(),
                urlCapa(noticia.getCapaImagemId()), noticia.getPublicadaEm());
    }

    public PaginaPublicaResposta paraPagina(Pagina pagina) {
        return new PaginaPublicaResposta(pagina.getEndereco(), pagina.getTitulo(), pagina.getConteudo(),
                urlCapa(pagina.getCapaImagemId()));
    }

    public List<ModalidadePublicaResposta> paraModalidades(List<ModalidadeInscricao> modalidades) {
        return modalidades.stream().map(this::paraModalidade).toList();
    }

    private ModalidadePublicaResposta paraModalidade(ModalidadeInscricao modalidade) {
        DisponibilidadeModalidade disponibilidade = modalidade.getVagasOcupadas() < modalidade.getQuantidade()
                ? DisponibilidadeModalidade.DISPONIVEL
                : DisponibilidadeModalidade.ESGOTADA;
        return new ModalidadePublicaResposta(modalidade.getId(), modalidade.getNome(),
                modalidade.getTipo().name(), modalidade.getPreco(), disponibilidade);
    }

    private NoticiaResumoPublicaResposta paraResumo(Noticia noticia) {
        return new NoticiaResumoPublicaResposta(noticia.getId(), noticia.getTitulo(),
                urlCapa(noticia.getCapaImagemId()), noticia.getPublicadaEm());
    }

    private static String urlCapa(UUID capaImagemId) {
        return capaImagemId == null ? null : "/api/v1/imagens/" + capaImagemId;
    }
}
