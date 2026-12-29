package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ImagemSiteResposta;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoEnviarImagemSite;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoObterImagemSite;
import com.econference.utilitario.excecao.NegocioExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ControladorImagemSite {

    static final long LIMITE_IMAGEM_BYTES = 10L * 1024 * 1024;

    private final CasoUsoEnviarImagemSite enviarImagem;
    private final CasoUsoObterImagemSite obterImagem;

    @PostMapping(value = "/api/v1/eventos/{eventoId}/imagens", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImagemSiteResposta> enviar(@PathVariable UUID eventoId,
                                                     @RequestParam(value = "arquivo", required = false) MultipartFile arquivo)
            throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioExcecao("O arquivo da imagem é obrigatório");
        }
        if (arquivo.getSize() > LIMITE_IMAGEM_BYTES) {
            throw new MaxUploadSizeExceededException(LIMITE_IMAGEM_BYTES);
        }
        var imagem = enviarImagem.enviarImagem(eventoId, arquivo.getBytes());
        String url = "/api/v1/imagens/" + imagem.getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ImagemSiteResposta(imagem.getId(), url, imagem.getTipoMidia(), imagem.getTamanho()));
    }

    @GetMapping("/api/v1/imagens/{imagemId}")
    public ResponseEntity<byte[]> obter(@PathVariable UUID imagemId) {
        var imagem = obterImagem.obterImagem(imagemId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.tipoMidia()))
                .body(imagem.conteudo());
    }
}
