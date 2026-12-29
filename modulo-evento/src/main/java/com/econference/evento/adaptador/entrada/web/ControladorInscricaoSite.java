package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoInscricao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.RespostaInscricaoCriada;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao.ComandoInscricao;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.RespostaErro;
import com.econference.utilitario.limite.ServicoLimiteTaxa;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** Inscri\u00e7\u00e3o p\u00fablica sem login (SPEC-API-31); a rota fica liberada em ConfiguracaoSeguranca, com CSRF. */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
public class ControladorInscricaoSite {

    private static final int LIMITE_TENTATIVAS_POR_IP = 100;
    private static final Duration JANELA_TENTATIVAS = Duration.ofHours(1);

    private final CasoUsoInscricao inscricoes;
    private final ServicoLimiteTaxa servicoLimiteTaxa;
    private final Validator validador;

    /**
     * O limite conta toda tentativa bem formada (inclusive recusada por validacao); JSON ou UUID malformado
     * nao chega aqui, pois o Jackson falha antes. Por isso a validacao e manual, depois do limite.
     */
    @PostMapping("/{endereco}/inscricoes")
    public ResponseEntity<?> inscrever(@PathVariable String endereco,
                                       @RequestBody RequisicaoInscricao requisicao,
                                       HttpServletRequest request) {
        servicoLimiteTaxa.verificarERegistrar("inscricao:" + request.getRemoteAddr(),
                LIMITE_TENTATIVAS_POR_IP, JANELA_TENTATIVAS);

        Map<String, String> erros = validar(requisicao);
        if (!erros.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new RespostaErro("Falha na validação", "ERRO_VALIDACAO", erros));
        }

        CasoUsoInscricao.Resultado resultado = inscricoes.inscrever(endereco, new ComandoInscricao(
                requisicao.modalidadeId(),
                requisicao.primeiroNome(),
                requisicao.sobrenome(),
                requisicao.email(),
                Boolean.TRUE.equals(requisicao.aceitePrivacidade())));
        if (resultado.jaInscrito()) {
            throw new ConflitoNegocioExcecao("EMAIL_JA_INSCRITO",
                    "Este e-mail j\u00e1 est\u00e1 inscrito neste evento");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RespostaInscricaoCriada.de(resultado.inscricao(), resultado.modalidade()));
    }

    private Map<String, String> validar(RequisicaoInscricao requisicao) {
        Map<String, String> erros = new LinkedHashMap<>();
        for (ConstraintViolation<RequisicaoInscricao> violacao : validador.validate(requisicao)) {
            erros.putIfAbsent(violacao.getPropertyPath().toString(), violacao.getMessage());
        }
        return erros;
    }
}
