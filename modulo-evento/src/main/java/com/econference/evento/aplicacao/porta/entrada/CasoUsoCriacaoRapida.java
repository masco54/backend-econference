package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.TipoEvento;
import com.econference.utilitario.contrato.PortaCriacaoContaOrganizador.ContaCriada;
import org.springframework.http.ResponseCookie;

public interface CasoUsoCriacaoRapida {

    ResultadoCriacaoRapida criar(ComandoCriacaoRapida comando);

    record ComandoCriacaoRapida(String primeiroNome, String sobrenome, String nomeEvento, String email, String senha,
                                TipoEvento tipo) {
    }

    record ResultadoCriacaoRapida(ContaCriada conta, Evento evento, ResponseCookie cookie) {
    }
}
