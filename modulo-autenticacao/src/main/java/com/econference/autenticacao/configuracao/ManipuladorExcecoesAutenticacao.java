package com.econference.autenticacao.configuracao;

import com.econference.autenticacao.aplicacao.excecao.EmailJaExisteExcecao;
import com.econference.autenticacao.aplicacao.excecao.EmailNaoVerificadoExcecao;
import com.econference.autenticacao.aplicacao.excecao.TokenInvalidoExcecao;
import com.econference.utilitario.excecao.RespostaErro;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManipuladorExcecoesAutenticacao {

    @ExceptionHandler(EmailJaExisteExcecao.class)
    public ResponseEntity<RespostaErro> handleEmailExists(EmailJaExisteExcecao ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new RespostaErro(ex.getMessage(), "EMAIL_ALREADY_EXISTS"));
    }

    @ExceptionHandler(EmailNaoVerificadoExcecao.class)
    public ResponseEntity<RespostaErro> handleEmailNotVerified(EmailNaoVerificadoExcecao ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new RespostaErro(ex.getMessage(), "EMAIL_NOT_VERIFIED"));
    }

    @ExceptionHandler(TokenInvalidoExcecao.class)
    public ResponseEntity<RespostaErro> handleInvalidToken(TokenInvalidoExcecao ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro(ex.getMessage(), "INVALID_TOKEN"));
    }
}
