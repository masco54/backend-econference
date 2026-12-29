package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoConsultaInscricao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.RespostaInscricaoDetalhe;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consulta pública da inscrição pelo token (SPEC-API-32); liberada em ConfiguracaoSeguranca, com CSRF. */
@RestController
@RequestMapping("/api/v1/inscricoes")
@RequiredArgsConstructor
public class ControladorConsultaInscricao {

    private final CasoUsoInscricao inscricoes;

    @PostMapping("/consulta")
    public RespostaInscricaoDetalhe consultar(@Valid @RequestBody RequisicaoConsultaInscricao requisicao) {
        return RespostaInscricaoDetalhe.de(inscricoes.consultar(requisicao.token()));
    }
}
