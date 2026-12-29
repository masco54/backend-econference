package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoCriacaoRapida;
import com.econference.evento.adaptador.entrada.web.dto.resposta.RespostaCriacaoRapida;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriacaoRapida;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriacaoRapida.ComandoCriacaoRapida;
import com.econference.evento.dominio.TipoEvento;
import com.econference.utilitario.excecao.RespostaErro;
import com.econference.utilitario.limite.ServicoLimiteTaxa;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/eventos/criacao-rapida")
@RequiredArgsConstructor
public class ControladorCriacaoRapida {

    private static final int LIMITE_CRIACOES_POR_IP = 10;
    private static final Duration JANELA_CRIACAO = Duration.ofHours(1);
    private static final int LIMITE_BYTES_SENHA = 72;

    private final CasoUsoCriacaoRapida criacaoRapida;
    private final ServicoLimiteTaxa servicoLimiteTaxa;
    private final Validator validador;

    @PostMapping
    public ResponseEntity<?> criar(@RequestBody RequisicaoCriacaoRapida requisicao, HttpServletRequest request) {
        String chave = "criacao-rapida:" + request.getRemoteAddr();
        servicoLimiteTaxa.verificarPermitido(chave, LIMITE_CRIACOES_POR_IP, JANELA_CRIACAO);
        servicoLimiteTaxa.registrar(chave, JANELA_CRIACAO);

        Map<String, String> erros = validar(requisicao);
        if (!erros.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new RespostaErro("Falha na validação", "ERRO_VALIDACAO", erros));
        }

        var resultado = criacaoRapida.criar(new ComandoCriacaoRapida(
                requisicao.primeiroNome(),
                requisicao.sobrenome(),
                requisicao.nomeEvento(),
                requisicao.email(),
                requisicao.senha(),
                TipoEvento.valueOf(requisicao.tipoEvento())));

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, resultado.cookie().toString())
                .body(RespostaCriacaoRapida.de(resultado));
    }

    private Map<String, String> validar(RequisicaoCriacaoRapida requisicao) {
        Map<String, String> erros = new LinkedHashMap<>();
        for (ConstraintViolation<RequisicaoCriacaoRapida> violacao : validador.validate(requisicao)) {
            erros.putIfAbsent(violacao.getPropertyPath().toString(), violacao.getMessage());
        }
        if (requisicao.senha() != null
                && requisicao.senha().getBytes(StandardCharsets.UTF_8).length > LIMITE_BYTES_SENHA) {
            erros.putIfAbsent("senha", "A senha deve ter no máximo 72 bytes (limite do BCrypt)");
        }
        return erros;
    }
}
