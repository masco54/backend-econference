package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorModalidade;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoModalidade;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ModalidadeResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarModalidades;
import com.econference.evento.dominio.DadosModalidade;
import com.econference.evento.dominio.TipoModalidade;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/eventos/{eventoId}/modalidades")
@RequiredArgsConstructor
public class ControladorModalidade {

    private final CasoUsoGerenciarModalidades modalidades;
    private final MapeadorModalidade mapeador;

    @GetMapping
    public List<ModalidadeResposta> listar(@PathVariable UUID eventoId) {
        return modalidades.listar(eventoId).stream().map(mapeador::paraResposta).toList();
    }

    @PostMapping
    public ResponseEntity<ModalidadeResposta> criar(@PathVariable UUID eventoId,
                                                    @Valid @RequestBody RequisicaoModalidade requisicao) {
        var criada = modalidades.criar(eventoId, paraDados(requisicao));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapeador.paraResposta(criada));
    }

    @PutMapping("/{modalidadeId}")
    public ModalidadeResposta atualizar(@PathVariable UUID eventoId,
                                        @PathVariable UUID modalidadeId,
                                        @Valid @RequestBody RequisicaoModalidade requisicao) {
        var atualizada = modalidades.atualizar(eventoId, modalidadeId, paraDados(requisicao));
        return mapeador.paraResposta(atualizada);
    }

    private static DadosModalidade paraDados(RequisicaoModalidade requisicao) {
        return new DadosModalidade(
                requisicao.nome(),
                TipoModalidade.valueOf(requisicao.tipo()),
                requisicao.preco(),
                requisicao.quantidade(),
                requisicao.ordem(),
                requisicao.ativa() == null || requisicao.ativa());
    }
}
