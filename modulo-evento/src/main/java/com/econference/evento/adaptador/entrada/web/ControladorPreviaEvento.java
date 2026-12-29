package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorConteudoSitePublico;
import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorSitePublico;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.ModalidadePublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.NoticiaPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaNoticiasPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSitePublicoResposta.PaginaPublicaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoPreviaEvento;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Prévia do site para organizadores (SPEC-API-44 a 48). Só leitura. */
@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/previa")
@RequiredArgsConstructor
public class ControladorPreviaEvento {

    private final CasoUsoPreviaEvento previa;
    private final MapeadorSitePublico mapeador;
    private final MapeadorConteudoSitePublico mapeadorConteudo;

    @GetMapping
    public SitePublicoResposta consultar(@PathVariable UUID eventoId) {
        return mapeador.paraResposta(previa.consultar(eventoId));
    }

    @GetMapping("/noticias")
    public PaginaNoticiasPublicaResposta listarNoticias(@PathVariable UUID eventoId,
                                                        @RequestParam(defaultValue = "0") int pagina,
                                                        @RequestParam(defaultValue = "20") int tamanho) {
        return mapeadorConteudo.paraPaginaNoticias(previa.listarNoticias(eventoId, pagina, tamanho));
    }

    @GetMapping("/noticias/{noticiaId}")
    public NoticiaPublicaResposta obterNoticia(@PathVariable UUID eventoId, @PathVariable UUID noticiaId) {
        return mapeadorConteudo.paraNoticia(previa.obterNoticia(eventoId, noticiaId));
    }

    @GetMapping("/paginas/{paginaEndereco}")
    public PaginaPublicaResposta obterPagina(@PathVariable UUID eventoId, @PathVariable String paginaEndereco) {
        return mapeadorConteudo.paraPagina(previa.obterPagina(eventoId, paginaEndereco));
    }

    @GetMapping("/modalidades")
    public List<ModalidadePublicaResposta> listarModalidades(@PathVariable UUID eventoId) {
        return mapeadorConteudo.paraModalidades(previa.listarModalidades(eventoId));
    }
}
