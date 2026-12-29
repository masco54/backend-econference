package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.resposta.InscritoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaInscritosResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Lista de inscritos para a equipe do evento (SPEC-API-33); a permissão vem de ServicoAcessoEvento. */
@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/inscricoes")
@RequiredArgsConstructor
public class ControladorInscritosEvento {

    private final CasoUsoInscricao inscricoes;

    @GetMapping
    public PaginaInscritosResposta listar(@PathVariable UUID eventoId,
                                          @RequestParam(defaultValue = "0") int pagina,
                                          @RequestParam(defaultValue = "20") int tamanho) {
        var resultado = inscricoes.listarInscritos(eventoId, pagina, tamanho);
        return new PaginaInscritosResposta(
                resultado.itens().stream().map(InscritoResposta::de).toList(),
                resultado.pagina(), resultado.tamanho(), resultado.totalItens(), resultado.totalPaginas());
    }
}
