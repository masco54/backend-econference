package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorConteudoSite;
import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorDesignSite;
import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorEvento;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoConteudoSite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoDesignSite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoSiteEvento;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSiteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DesignSiteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DisponibilidadeEnderecoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SugestaoEnderecoResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoSiteEvento;
import com.econference.evento.dominio.DisponibilidadeEndereco;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Endereço, design e conteúdo do site do evento (SPEC-API-11, 12, 50 e 52). */
@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/site")
@RequiredArgsConstructor
public class ControladorSiteEvento {

    private final CasoUsoSiteEvento siteEvento;
    private final MapeadorEvento mapeador;
    private final MapeadorDesignSite mapeadorDesign;
    private final MapeadorConteudoSite mapeadorConteudo;

    @PutMapping
    public EventoResposta definirEndereco(@PathVariable UUID eventoId,
                                          @RequestBody RequisicaoSiteEvento requisicao) {
        return mapeador.paraResposta(siteEvento.definirEndereco(eventoId, requisicao.enderecoSite()));
    }

    @GetMapping("/design")
    public DesignSiteResposta consultarDesign(@PathVariable UUID eventoId) {
        return mapeadorDesign.paraResposta(siteEvento.consultarDesign(eventoId));
    }

    @PutMapping("/design")
    public DesignSiteResposta definirDesign(@PathVariable UUID eventoId,
                                            @RequestBody RequisicaoDesignSite requisicao) {
        return mapeadorDesign.paraResposta(
                siteEvento.definirDesign(eventoId, mapeadorDesign.paraDominio(requisicao)).getDesign());
    }

    @GetMapping("/conteudo")
    public ConteudoSiteResposta consultarConteudo(@PathVariable UUID eventoId) {
        return mapeadorConteudo.paraResposta(siteEvento.consultarConteudo(eventoId));
    }

    @PutMapping("/conteudo")
    public ConteudoSiteResposta definirConteudo(@PathVariable UUID eventoId,
                                                @RequestBody RequisicaoConteudoSite requisicao) {
        return mapeadorConteudo.paraResposta(
                siteEvento.definirConteudo(eventoId, mapeadorConteudo.paraDominio(requisicao)).conteudoOuVazio());
    }

    @GetMapping("/endereco/disponibilidade")
    public DisponibilidadeEnderecoResposta verificarDisponibilidade(@PathVariable UUID eventoId,
                                                                    @RequestParam String endereco) {
        DisponibilidadeEndereco disponibilidade = siteEvento.verificarDisponibilidade(eventoId, endereco);
        return new DisponibilidadeEnderecoResposta(
                disponibilidade.endereco(), disponibilidade.disponivel(), disponibilidade.motivo());
    }

    @GetMapping("/endereco/sugestao")
    public SugestaoEnderecoResposta sugerirEndereco(@PathVariable UUID eventoId) {
        return new SugestaoEnderecoResposta(siteEvento.sugerirEndereco(eventoId));
    }
}
