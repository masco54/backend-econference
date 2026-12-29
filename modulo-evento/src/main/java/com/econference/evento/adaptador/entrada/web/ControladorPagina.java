package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoOrdemPaginas;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoPagina;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaResumoResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarPaginas;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarPaginas.ComandoPagina;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/paginas")
@RequiredArgsConstructor
public class ControladorPagina {

    private final CasoUsoGerenciarPaginas paginas;

    @GetMapping
    public List<PaginaResumoResposta> listar(@PathVariable UUID eventoId) {
        return paginas.listar(eventoId).stream().map(PaginaResumoResposta::de).toList();
    }

    @PostMapping
    public ResponseEntity<PaginaResposta> criar(@PathVariable UUID eventoId,
                                                @Valid @RequestBody RequisicaoPagina requisicao) {
        var pagina = paginas.criar(eventoId, comando(requisicao));
        return ResponseEntity.status(HttpStatus.CREATED).body(PaginaResposta.de(pagina));
    }

    @GetMapping("/{paginaId}")
    public PaginaResposta obter(@PathVariable UUID eventoId, @PathVariable UUID paginaId) {
        return PaginaResposta.de(paginas.obter(eventoId, paginaId));
    }

    @PutMapping("/{paginaId}")
    public PaginaResposta atualizar(@PathVariable UUID eventoId,
                                    @PathVariable UUID paginaId,
                                    @Valid @RequestBody RequisicaoPagina requisicao) {
        return PaginaResposta.de(paginas.atualizar(eventoId, paginaId, comando(requisicao)));
    }

    @PostMapping("/{paginaId}/publicacao")
    public PaginaResposta publicar(@PathVariable UUID eventoId, @PathVariable UUID paginaId) {
        return PaginaResposta.de(paginas.publicar(eventoId, paginaId));
    }

    @PostMapping("/{paginaId}/despublicacao")
    public PaginaResposta despublicar(@PathVariable UUID eventoId, @PathVariable UUID paginaId) {
        return PaginaResposta.de(paginas.despublicar(eventoId, paginaId));
    }

    @PutMapping("/ordem")
    public List<PaginaResumoResposta> ordenar(@PathVariable UUID eventoId,
                                              @Valid @RequestBody RequisicaoOrdemPaginas requisicao) {
        return paginas.ordenar(eventoId, requisicao.paginaIds()).stream()
                .map(PaginaResumoResposta::de).toList();
    }

    @DeleteMapping("/{paginaId}")
    public ResponseEntity<Void> excluir(@PathVariable UUID eventoId, @PathVariable UUID paginaId) {
        paginas.excluir(eventoId, paginaId);
        return ResponseEntity.noContent().build();
    }

    private static ComandoPagina comando(RequisicaoPagina requisicao) {
        return new ComandoPagina(requisicao.titulo(), requisicao.conteudo(), requisicao.capaImagemId(),
                requisicao.endereco(), requisicao.ordem());
    }
}
