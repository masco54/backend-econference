package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ModalidadeResposta;
import com.econference.evento.dominio.ModalidadeInscricao;
import org.springframework.stereotype.Component;

@Component
public class MapeadorModalidade {

    public ModalidadeResposta paraResposta(ModalidadeInscricao modalidade) {
        return new ModalidadeResposta(
                modalidade.getId(),
                modalidade.getNome(),
                modalidade.getTipo().name(),
                modalidade.getPreco(),
                modalidade.getQuantidade(),
                modalidade.getOrdem(),
                modalidade.isAtiva(),
                modalidade.getVagasOcupadas());
    }
}
