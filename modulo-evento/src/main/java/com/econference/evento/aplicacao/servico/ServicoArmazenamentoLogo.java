package com.econference.evento.aplicacao.servico;

import com.econference.utilitario.excecao.ArquivoInvalidoExcecao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
@Slf4j
public class ServicoArmazenamentoLogo {

    private final Path diretorio;

    public ServicoArmazenamentoLogo(@Value("${app.evento.logo.diretorio}") String diretorio) {
        this.diretorio = Paths.get(diretorio).toAbsolutePath().normalize();
    }

    /**
     * Valida o tipo pelo conteúdo (magic bytes) e grava com nome UUID, sem usar o nome original (SPEC-SEG-06).
     *
     * @return nome do arquivo gravado no diretório configurado
     */
    public String armazenar(byte[] conteudo) {
        String extensao = extensaoPelo(conteudo);
        if (extensao == null) {
            throw new ArquivoInvalidoExcecao("LOGO_TIPO_INVALIDO", "O logo deve ser PNG, JPEG ou WebP");
        }
        String nome = UUID.randomUUID() + "." + extensao;
        try {
            Files.createDirectories(diretorio);
            Files.write(diretorio.resolve(nome), conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar o logo", e);
        }
        return nome;
    }

    public byte[] ler(String nome) {
        try {
            return Files.readAllBytes(diretorio.resolve(nome));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler o logo", e);
        }
    }

    public void remover(String nome) {
        if (nome == null) {
            return;
        }
        try {
            Files.deleteIfExists(diretorio.resolve(nome));
        } catch (IOException e) {
            log.warn("logo.remocao.falhou arquivo={} motivo={}", nome, e.getMessage());
        }
    }

    public static String tipoMidia(String nome) {
        if (nome.endsWith(".png")) {
            return "image/png";
        }
        if (nome.endsWith(".jpg")) {
            return "image/jpeg";
        }
        return "image/webp";
    }

    private static String extensaoPelo(byte[] c) {
        if (c.length >= 8 && (c[0] & 0xFF) == 0x89 && c[1] == 'P' && c[2] == 'N' && c[3] == 'G'
                && c[4] == 0x0D && c[5] == 0x0A && c[6] == 0x1A && c[7] == 0x0A) {
            return "png";
        }
        if (c.length >= 3 && (c[0] & 0xFF) == 0xFF && (c[1] & 0xFF) == 0xD8 && (c[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (c.length >= 12 && c[0] == 'R' && c[1] == 'I' && c[2] == 'F' && c[3] == 'F'
                && c[8] == 'W' && c[9] == 'E' && c[10] == 'B' && c[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
