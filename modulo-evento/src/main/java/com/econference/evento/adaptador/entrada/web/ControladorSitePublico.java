package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorSitePublico;
import com.econference.evento.adaptador.entrada.web.dto.resposta.SitePublicoResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoSitePublico;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Site público do evento, sem autenticação (SPEC-API-30). */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
public class ControladorSitePublico {

    private final CasoUsoSitePublico sitePublico;
    private final MapeadorSitePublico mapeador;

    @GetMapping("/{endereco}")
    public SitePublicoResposta consultar(@PathVariable String endereco) {
        return mapeador.paraResposta(sitePublico.consultar(endereco));
    }
}
