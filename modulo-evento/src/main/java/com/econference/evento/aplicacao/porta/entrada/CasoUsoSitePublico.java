package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.SitePublico;

public interface CasoUsoSitePublico {

    /** Endereço sem diferenciar maiúsculas; rascunho ou endereço inexistente geram {@code RecursoNaoEncontradoExcecao}. */
    SitePublico consultar(String endereco);
}
