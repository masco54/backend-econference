package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.util.List;

public record ChecklistResposta(boolean completo, List<ItemChecklistResposta> itens) {

    public record ItemChecklistResposta(String codigo, boolean concluido, String mensagem) {
    }
}
