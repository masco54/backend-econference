package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Inscricao;
import com.econference.evento.dominio.ModalidadeInscricao;

import java.util.UUID;

public interface CasoUsoInscricao {

    /** Inscreve sem login (SPEC-API-31). Erros de perÃ­odo, e-mail, modalidade e vaga viram {@code ConflitoNegocioExcecao}. */
    Resultado inscrever(String endereco, ComandoInscricao comando);

    record ComandoInscricao(UUID modalidadeId, String primeiroNome, String sobrenome, String email,
                            boolean aceitePrivacidade) {}

    record Resultado(Inscricao inscricao, ModalidadeInscricao modalidade, boolean jaInscrito) {}
}
