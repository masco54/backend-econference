package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.mapeador.MapeadorEvento;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoCriarEvento;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaEventosResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoAdministrarRascunhosEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoAtualizarEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConsultarEventos;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriarRascunhoEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriarRascunhoEvento.ComandoCriarRascunho;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoEnviarLogoEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoObterLogoEvento;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoAtualizarEvento;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ChecklistResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConsultarChecklistPublicacao;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoEncerrarEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoPublicarEvento;
import com.econference.evento.dominio.ConfiguracaoBasicaEvento;
import com.econference.evento.dominio.FormatoEvento;
import com.econference.evento.dominio.TipoEvento;
import com.econference.utilitario.excecao.NegocioExcecao;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/eventos")
@RequiredArgsConstructor
public class ControladorEvento {

    static final long LIMITE_LOGO_BYTES = 10L * 1024 * 1024;

    private final CasoUsoCriarRascunhoEvento criarRascunhoEvento;
    private final CasoUsoConsultarEventos consultarEventos;
    private final CasoUsoAtualizarEvento atualizarEvento;
    private final CasoUsoEnviarLogoEvento enviarLogoEvento;
    private final CasoUsoObterLogoEvento consultarLogo;
    private final CasoUsoConsultarChecklistPublicacao consultarChecklist;
    private final CasoUsoPublicarEvento publicarEvento;
    private final CasoUsoEncerrarEvento encerrarEvento;
    private final CasoUsoAdministrarRascunhosEvento administrarRascunhos;
    private final MapeadorEvento mapeador;

    @PostMapping
    public ResponseEntity<EventoResposta> criarRascunho(@Valid @RequestBody RequisicaoCriarEvento requisicao) {
        ComandoCriarRascunho comando = new ComandoCriarRascunho(
                requisicao.nome(),
                TipoEvento.valueOf(requisicao.tipo()),
                requisicao.formato() == null ? null : FormatoEvento.valueOf(requisicao.formato()));
        var evento = criarRascunhoEvento.criarRascunho(comando);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapeador.paraResposta(evento));
    }

    @GetMapping
    public PaginaEventosResposta listarMeusEventos(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return mapeador.paraPaginaMeusEventosResposta(consultarEventos.listarMeusEventos(pagina, tamanho));
    }

    @GetMapping("/{eventoId}")
    public EventoResposta obterMeuEvento(@PathVariable UUID eventoId) {
        return mapeador.paraResposta(consultarEventos.obterMeuEvento(eventoId));
    }

    @PutMapping("/{eventoId}")
    public EventoResposta atualizarEvento(@PathVariable UUID eventoId,
                                          @Valid @RequestBody RequisicaoAtualizarEvento requisicao) {
        ConfiguracaoBasicaEvento configuracao = new ConfiguracaoBasicaEvento(
                requisicao.nome(),
                requisicao.titulo(),
                requisicao.sigla(),
                requisicao.tema(),
                TipoEvento.valueOf(requisicao.tipo()),
                requisicao.formato() == null ? null : FormatoEvento.valueOf(requisicao.formato()),
                requisicao.dataInicio(),
                requisicao.dataTermino(),
                requisicao.localNome(),
                requisicao.localEndereco());
        return mapeador.paraResposta(atualizarEvento.atualizarConfiguracaoBasica(eventoId, configuracao));
    }

    @GetMapping("/{eventoId}/checklist")
    public ChecklistResposta consultarChecklist(@PathVariable UUID eventoId) {
        return mapeador.paraChecklistResposta(consultarChecklist.consultarChecklist(eventoId));
    }

    @PostMapping("/{eventoId}/publicacao")
    public EventoResposta publicarEvento(@PathVariable UUID eventoId) {
        return mapeador.paraResposta(publicarEvento.publicar(eventoId));
    }

    @PostMapping("/{eventoId}/encerramento")
    public EventoResposta encerrarEvento(@PathVariable UUID eventoId) {
        return mapeador.paraResposta(encerrarEvento.encerrar(eventoId));
    }

    @GetMapping("/administracao/rascunhos-vencidos")
    public PaginaEventosResposta listarRascunhosVencidos(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return mapeador.paraPaginaResposta(administrarRascunhos.listarRascunhosVencidos(pagina, tamanho));
    }

    @DeleteMapping("/{eventoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirRascunhoVencido(@PathVariable UUID eventoId) {
        administrarRascunhos.excluirRascunhoVencido(eventoId);
    }

    @GetMapping("/{eventoId}/logo")
    public ResponseEntity<byte[]> obterLogo(@PathVariable UUID eventoId) {
        var logo = consultarLogo.obterLogo(eventoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.tipoMidia()))
                .body(logo.conteudo());
    }

    @PostMapping(value = "/{eventoId}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EventoResposta enviarLogo(@PathVariable UUID eventoId,
                                     @RequestParam(value = "arquivo", required = false) MultipartFile arquivo)
            throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioExcecao("O arquivo do logo é obrigatório");
        }
        if (arquivo.getSize() > LIMITE_LOGO_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_LOGO_BYTES);
        }
        return mapeador.paraResposta(enviarLogoEvento.enviarLogo(eventoId, arquivo.getBytes()));
    }
}
