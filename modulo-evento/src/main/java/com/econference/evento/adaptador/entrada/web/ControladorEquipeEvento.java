package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorEquipe;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoConviteEquipe;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConviteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ListaConvitesResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarEquipe;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/eventos/{eventoId}/equipe")
@RequiredArgsConstructor
public class ControladorEquipeEvento {

    private final CasoUsoGerenciarEquipe equipe;
    private final MapeadorEquipe mapeador;

    @GetMapping
    public ListaConvitesResposta listar(@PathVariable UUID eventoId) {
        return mapeador.paraListaResposta(equipe.listar(eventoId));
    }

    @PostMapping("/convites")
    public ResponseEntity<ConviteResposta> convidar(@PathVariable UUID eventoId,
                                                    @Valid @RequestBody RequisicaoConviteEquipe requisicao) {
        var convite = equipe.convidar(eventoId, requisicao.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapeador.paraResposta(convite));
    }

    @PostMapping("/convites/{conviteId}/reenvio")
    public ConviteResposta reenviar(@PathVariable UUID eventoId, @PathVariable UUID conviteId) {
        return mapeador.paraResposta(equipe.reenviar(eventoId, conviteId));
    }

    @PostMapping("/convites/{conviteId}/revogacao")
    public ConviteResposta revogar(@PathVariable UUID eventoId, @PathVariable UUID conviteId) {
        return mapeador.paraResposta(equipe.revogar(eventoId, conviteId));
    }
}
