package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoAceiteConvite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoAtivacaoConvite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoConsultaConvite;
import com.econference.evento.adaptador.entrada.web.dto.resposta.RespostaCriacaoRapida;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador.ComandoAtivacao;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador.ConsultaConvite;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador.ResultadoAceite;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConvitesOrganizador.ResultadoAtivacao;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.RespostaErro;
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
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Rotas do convite de equipe: consulta e ativação são públicas (o token vai só no corpo); o aceite exige sessão. */
@RestController
@RequestMapping("/api/v1/convites")
@RequiredArgsConstructor
public class ControladorConvitesOrganizador {

    private static final int LIMITE_BYTES_SENHA = 72;

    private final CasoUsoConvitesOrganizador convites;
    private final PortaUsuarioAtual usuarioAtual;
    private final Validator validador;

    @PostMapping("/consulta")
    public ResponseEntity<?> consultar(@RequestBody RequisicaoConsultaConvite requisicao) {
        Map<String, String> erros = validar(requisicao);
        if (!erros.isEmpty()) {
            return erroValidacao(erros);
        }
        ConsultaConvite consulta = convites.consultar(requisicao.token());
        return ResponseEntity.ok(new RespostaConsultaConvite(consulta.nomeEvento(), consulta.email(),
                consulta.situacao(), consulta.expiraEm(), consulta.possuiConta()));
    }

    @PostMapping("/ativacao")
    public ResponseEntity<?> ativar(@RequestBody RequisicaoAtivacaoConvite requisicao) {
        Map<String, String> erros = validar(requisicao);
        if (!erros.isEmpty()) {
            return erroValidacao(erros);
        }
        ResultadoAtivacao resultado = convites.ativar(new ComandoAtivacao(
                requisicao.token(), requisicao.primeiroNome(), requisicao.sobrenome(), requisicao.senha()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, resultado.cookie().toString())
                .body(new RespostaAtivacaoConvite(resultado.eventoId(), new RespostaCriacaoRapida.UsuarioCriado(
                        resultado.usuarioId(), resultado.primeiroNome(), resultado.sobrenome(),
                        resultado.email(), resultado.emailVerificado(), resultado.papeis())));
    }

    @PostMapping("/aceite")
    public ResponseEntity<?> aceitar(@RequestBody RequisicaoAceiteConvite requisicao) {
        Map<String, String> erros = validar(requisicao);
        if (!erros.isEmpty()) {
            return erroValidacao(erros);
        }
        ResultadoAceite aceite = convites.aceitarLogado(usuarioAtual.obterUsuarioAtual().id(), requisicao.token());
        return ResponseEntity.ok(new RespostaAceiteConvite(aceite.eventoId(), aceite.nomeEvento()));
    }

    private ResponseEntity<RespostaErro> erroValidacao(Map<String, String> erros) {
        return ResponseEntity.badRequest()
                .body(new RespostaErro("Falha na validação", "ERRO_VALIDACAO", erros));
    }

    private Map<String, String> validar(Object requisicao) {
        Map<String, String> erros = new LinkedHashMap<>();
        for (ConstraintViolation<Object> violacao : validador.validate(requisicao)) {
            erros.putIfAbsent(violacao.getPropertyPath().toString(), violacao.getMessage());
        }
        if (requisicao instanceof RequisicaoAtivacaoConvite ativacao && ativacao.senha() != null
                && ativacao.senha().getBytes(StandardCharsets.UTF_8).length > LIMITE_BYTES_SENHA) {
            erros.putIfAbsent("senha", "A senha deve ter no máximo 72 bytes (limite do BCrypt)");
        }
        return erros;
    }

    public record RespostaConsultaConvite(String nomeEvento, String email, String situacao, Instant expiraEm,
                                          boolean possuiConta) {
    }

    public record RespostaAtivacaoConvite(UUID eventoId, RespostaCriacaoRapida.UsuarioCriado usuario) {
    }

    public record RespostaAceiteConvite(UUID eventoId, String nomeEvento) {
    }
}
