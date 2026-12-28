package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ConviteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ListaConvitesResposta;
import com.econference.evento.dominio.ConviteEquipe;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MapeadorEquipe {

    public ConviteResposta paraResposta(ConviteEquipe convite) {
        return new ConviteResposta(
                convite.conviteId(),
                convite.email(),
                convite.situacao(),
                convite.convidadoEm(),
                convite.enviadoEm(),
                convite.expiraEm(),
                convite.aceitoEm(),
                convite.revogadoEm());
    }

    public ListaConvitesResposta paraListaResposta(List<ConviteEquipe> convites) {
        return new ListaConvitesResposta(convites.stream().map(this::paraResposta).toList());
    }
}
