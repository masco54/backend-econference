package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.DadosModalidade;
import com.econference.evento.dominio.ModalidadeInscricao;

import java.util.List;
import java.util.UUID;

public interface CasoUsoGerenciarModalidades {

    List<ModalidadeInscricao> listar(UUID eventoId);

    ModalidadeInscricao criar(UUID eventoId, DadosModalidade dados);

    ModalidadeInscricao atualizar(UUID eventoId, UUID modalidadeId, DadosModalidade dados);
}
