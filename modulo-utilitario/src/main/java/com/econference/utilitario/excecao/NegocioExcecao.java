package com.econference.utilitario.excecao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class NegocioExcecao extends RuntimeException {

    public NegocioExcecao(String message) {
        super(message);
    }
}
