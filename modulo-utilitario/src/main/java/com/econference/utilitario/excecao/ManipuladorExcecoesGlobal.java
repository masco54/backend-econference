package com.econference.utilitario.excecao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.persistence.EntityNotFoundException;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ManipuladorExcecoesGlobal {

    private static final Logger log = LoggerFactory.getLogger(ManipuladorExcecoesGlobal.class);

    @ExceptionHandler(RecursoNaoEncontradoExcecao.class)
    public ResponseEntity<RespostaErro> handleNotFound(RecursoNaoEncontradoExcecao ex) {
        log.warn("Recurso não encontrado: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new RespostaErro(ex.getMessage(), "NAO_ENCONTRADO"));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<RespostaErro> handleEntityNotFound(EntityNotFoundException ex) {
        log.warn("Entidade não encontrada: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new RespostaErro(ex.getMessage(), "NAO_ENCONTRADO"));
    }

    @ExceptionHandler(NegocioExcecao.class)
    public ResponseEntity<RespostaErro> handleBusiness(NegocioExcecao ex) {
        log.warn("Erro de negócio: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro(ex.getMessage(), "ERRO_VALIDACAO"));
    }

    @ExceptionHandler(ConflitoNegocioExcecao.class)
    public ResponseEntity<RespostaErro> handleConflito(ConflitoNegocioExcecao ex) {
        log.warn("Conflito de negócio {}: {}", ex.getCodigo(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new RespostaErro(ex.getMessage(), ex.getCodigo(), ex.getDetalhes()));
    }

    @ExceptionHandler(ArquivoInvalidoExcecao.class)
    public ResponseEntity<RespostaErro> handleArquivoInvalido(ArquivoInvalidoExcecao ex) {
        log.warn("Arquivo inválido {}: {}", ex.getCodigo(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro(ex.getMessage(), ex.getCodigo()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<RespostaErro> handleUploadExcedido(MaxUploadSizeExceededException ex, WebRequest requisicao) {
        log.warn("Upload acima do limite: {}", ex.getMessage());
        String codigo = requisicao.getDescription(false).contains("/imagens")
                ? "IMAGEM_TAMANHO_EXCEDIDO" : "LOGO_TAMANHO_EXCEDIDO";
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new RespostaErro("Arquivo excede o tamanho máximo de 10 MB", codigo));
    }

    @ExceptionHandler(AutenticacaoExcecao.class)
    public ResponseEntity<RespostaErro> handleAuth(AutenticacaoExcecao ex) {
        log.warn("Erro de autenticação: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new RespostaErro(ex.getMessage(), "NAO_AUTENTICADO"));
    }

    @ExceptionHandler(LimiteTentativasExcedidoExcecao.class)
    public ResponseEntity<RespostaErro> handleLimiteTentativas(LimiteTentativasExcedidoExcecao ex) {
        log.warn("Limite de tentativas excedido: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosParaNovaTentativa()))
                .body(new RespostaErro(ex.getMessage(), "LIMITE_TENTATIVAS_EXCEDIDO"));
    }

    @ExceptionHandler(AcessoNegadoExcecao.class)
    public ResponseEntity<RespostaErro> handleForbidden(AcessoNegadoExcecao ex) {
        log.warn("Acesso negado {}: {}", ex.getCodigo(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new RespostaErro(ex.getMessage(), ex.getCodigo()));
    }

    @ExceptionHandler(ErroRequisicaoExcecao.class)
    public ResponseEntity<RespostaErro> handleErroRequisicao(ErroRequisicaoExcecao ex) {
        log.warn("Erro de requisição {}: {}", ex.getCodigo(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro(ex.getMessage(), ex.getCodigo(), ex.getDetalhes()));
    }

    /** JSON malformado ou tipo incompatível no corpo. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespostaErro> handleCorpoIlegivel(HttpMessageNotReadableException ex) {
        log.warn("Corpo da requisição ilegível: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro("Corpo da requisição inválido", "ERRO_VALIDACAO"));
    }

    /** Parâmetro de caminho ou de consulta com tipo inválido, como UUID malformado. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<RespostaErro> handleParametroInvalido(Exception ex) {
        log.warn("Parâmetro inválido: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro("Parâmetro inválido", "ERRO_VALIDACAO"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespostaErro> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage()));
        log.warn("Erro de validação: {}", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new RespostaErro("Falha na validação", "ERRO_VALIDACAO", errors));
    }

    /**
     * Lida com Content-Type não suportado (ex: front-end enviando text/plain em vez de application/json).
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<RespostaErro> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        log.warn("Content-Type não suportado: {}. Tipos aceitos: {}", ex.getContentType(), ex.getSupportedMediaTypes());
        String msg = "Content-Type '" + ex.getContentType() + "' não é suportado. Use 'application/json'.";
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new RespostaErro(msg, "TIPO_MIDIA_NAO_SUPORTADO"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespostaErro> handleGeneric(Exception ex) {
        log.error("Erro inesperado: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new RespostaErro("Erro interno do servidor", "ERRO_INTERNO"));
    }
}
