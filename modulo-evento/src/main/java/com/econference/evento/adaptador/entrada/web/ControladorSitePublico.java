package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorSitePublico;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta;
import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorConteudoSitePublico;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.ModalidadePublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.NoticiaPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaNoticiasPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaPublicaResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConteudoSitePublico;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoSitePublico;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Site público do evento, sem autenticação (SPEC-API-30). */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
public class ControladorSitePublico {

    private final CasoUsoSitePublico sitePublico;
    private final CasoUsoConteudoSitePublico conteudo;
    private final MapeadorSitePublico mapeador;
    private final MapeadorConteudoSitePublico mapeadorConteudo;

    @GetMapping("/{endereco}")
    public SitePublicoResposta consultar(@PathVariable String endereco) {
        return mapeador.paraResposta(sitePublico.consultar(endereco));
    }

    @GetMapping("/{endereco}/noticias")
    public PaginaNoticiasPublicaResposta listarNoticias(@PathVariable String endereco,
                                                        @RequestParam(defaultValue = "0") int pagina,
                                                        @RequestParam(defaultValue = "20") int tamanho) {
        return mapeadorConteudo.paraPaginaNoticias(conteudo.listarNoticias(endereco, pagina, tamanho));
    }

    @GetMapping("/{endereco}/noticias/{noticiaId}")
    public NoticiaPublicaResposta obterNoticia(@PathVariable String endereco, @PathVariable UUID noticiaId) {
        return mapeadorConteudo.paraNoticia(conteudo.obterNoticia(endereco, noticiaId));
    }

    @GetMapping("/{endereco}/paginas/{paginaEndereco}")
    public PaginaPublicaResposta obterPagina(@PathVariable String endereco,
                                             @PathVariable String paginaEndereco) {
        return mapeadorConteudo.paraPagina(conteudo.obterPagina(endereco, paginaEndereco));
    }

    @GetMapping("/{endereco}/modalidades")
    public List<ModalidadePublicaResposta> listarModalidades(@PathVariable String endereco) {
        return mapeadorConteudo.paraModalidades(conteudo.listarModalidades(endereco));
    }
}
