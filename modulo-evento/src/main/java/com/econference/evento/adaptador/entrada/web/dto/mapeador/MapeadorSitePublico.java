package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorConteudoSite;
import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorDesignSite;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta.InscricaoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta.PaginaMenuResposta;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PeriodoInscricao;
import com.econference.evento.dominio.SitePublico;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MapeadorSitePublico {

    private static final String TEMA_SITE_PADRAO = "PADRAO";

    private final MapeadorEvento mapeadorEvento;
    private final MapeadorDesignSite mapeadorDesign;
    private final MapeadorConteudoSite mapeadorConteudo;

    public SitePublicoResposta paraResposta(SitePublico site) {
        Evento evento = site.evento();
        PeriodoInscricao periodo = evento.periodoInscricao();
        return new SitePublicoResposta(
                evento.getEnderecoSite(),
                TEMA_SITE_PADRAO,
                evento.getStatus().name(),
                evento.getNome(),
                evento.getTitulo(),
                evento.getSigla(),
                evento.getTema(),
                evento.getTipo().name(),
                evento.getFormato() == null ? null : evento.getFormato().name(),
                evento.getDataInicioUtc(),
                evento.getDataTerminoUtc(),
                evento.getLocalNome(),
                evento.getLocalEndereco(),
                mapeadorEvento.urlLogo(evento),
                new InscricaoResposta(
                        site.situacaoInscricao().name(),
                        periodo.inicio(),
                        periodo.termino(),
                        periodo.prorrogacao(),
                        periodo.encerramentoEfetivo()),
                site.paginasPublicadas().stream()
                        .map(pagina -> new PaginaMenuResposta(pagina.getEndereco(), pagina.getTitulo(), pagina.getOrdem()))
                        .toList(),
                mapeadorDesign.paraResposta(evento.getDesign()),
                mapeadorConteudo.paraResposta(evento.conteudoOuVazio()));
    }
}
