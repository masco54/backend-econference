package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoInscricao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.RespostaInscricaoCriada;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao.ComandoInscricao;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** InscriÃ§Ã£o pÃºblica sem login (SPEC-API-31); a rota fica liberada em ConfiguracaoSeguranca, com CSRF. */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
public class ControladorInscricaoSite {

    private final CasoUsoInscricao inscricoes;

    @PostMapping("/{endereco}/inscricoes")
    @ResponseStatus(HttpStatus.CREATED)
    public RespostaInscricaoCriada inscrever(@PathVariable String endereco,
                                             @Valid @RequestBody RequisicaoInscricao requisicao) {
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
        return RespostaInscricaoCriada.de(resultado.inscricao(), resultado.modalidade());
    }
}
