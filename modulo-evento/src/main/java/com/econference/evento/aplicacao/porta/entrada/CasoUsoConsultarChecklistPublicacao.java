package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ChecklistPublicacao;

import java.util.UUID;

public interface CasoUsoConsultarChecklistPublicacao {

    ChecklistPublicacao consultarChecklist(UUID eventoId);
}
