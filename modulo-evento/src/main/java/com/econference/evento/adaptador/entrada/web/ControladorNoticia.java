package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoNoticia;
import com.econference.evento.adaptador.entrada.web.dto.resposta.NoticiaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.NoticiaResumoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaNoticiasResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarNoticias;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarNoticias.ComandoNoticia;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/noticias")
@RequiredArgsConstructor
public class ControladorNoticia {

    private final CasoUsoGerenciarNoticias noticias;

    @GetMapping
    public PaginaNoticiasResposta listar(@PathVariable UUID eventoId,
                                         @RequestParam(defaultValue = "0") int pagina,
                                         @RequestParam(defaultValue = "20") int tamanho) {
        var resultado = noticias.listar(eventoId, pagina, tamanho);
        return new PaginaNoticiasResposta(
                resultado.itens().stream().map(NoticiaResumoResposta::de).toList(),
                resultado.pagina(), resultado.tamanho(), resultado.totalItens(), resultado.totalPaginas());
    }

    @PostMapping
    public ResponseEntity<NoticiaResposta> criar(@PathVariable UUID eventoId,
                                                 @Valid @RequestBody RequisicaoNoticia requisicao) {
        var noticia = noticias.criar(eventoId, comando(requisicao));
        return ResponseEntity.status(HttpStatus.CREATED).body(NoticiaResposta.de(noticia));
    }

    @GetMapping("/{noticiaId}")
    public NoticiaResposta obter(@PathVariable UUID eventoId, @PathVariable UUID noticiaId) {
        return NoticiaResposta.de(noticias.obter(eventoId, noticiaId));
    }

    @PutMapping("/{noticiaId}")
    public NoticiaResposta atualizar(@PathVariable UUID eventoId,
                                     @PathVariable UUID noticiaId,
                                     @Valid @RequestBody RequisicaoNoticia requisicao) {
        return NoticiaResposta.de(noticias.atualizar(eventoId, noticiaId, comando(requisicao)));
    }

    @DeleteMapping("/{noticiaId}")
    public ResponseEntity<Void> excluir(@PathVariable UUID eventoId, @PathVariable UUID noticiaId) {
        noticias.excluir(eventoId, noticiaId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{noticiaId}/publicacao")
    public NoticiaResposta publicar(@PathVariable UUID eventoId, @PathVariable UUID noticiaId) {
        return NoticiaResposta.de(noticias.publicar(eventoId, noticiaId));
    }

    @PostMapping("/{noticiaId}/despublicacao")
    public NoticiaResposta despublicar(@PathVariable UUID eventoId, @PathVariable UUID noticiaId) {
        return NoticiaResposta.de(noticias.despublicar(eventoId, noticiaId));
    }

    private static ComandoNoticia comando(RequisicaoNoticia requisicao) {
        return new ComandoNoticia(requisicao.titulo(), requisicao.conteudo(), requisicao.capaImagemId());
    }
}
