package com.econference.evento.aplicacao.servico;

import com.econference.evento.dominio.FormatoImagem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** Mesmo mecanismo do logo (SPEC-DEC-10), em diretório próprio. */
@Service
@Slf4j
public class ServicoArmazenamentoImagem {

    private final Path diretorio;

    public ServicoArmazenamentoImagem(@Value("${app.site.imagens.diretorio}") String diretorio) {
        this.diretorio = Paths.get(diretorio).toAbsolutePath().normalize();
    }

    /** Grava com nome UUID, sem usar o nome original (SPEC-SEG-07). */
    public String armazenar(byte[] conteudo, FormatoImagem formato) {
        String nome = UUID.randomUUID() + "." + formato.extensao();
        try {
            Files.createDirectories(diretorio);
            Files.write(diretorio.resolve(nome), conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar a imagem", e);
        }
        return nome;
    }

    public byte[] ler(String nome) {
        try {
            return Files.readAllBytes(diretorio.resolve(nome));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler a imagem", e);
        }
    }

    public void remover(String nome) {
        try {
            Files.deleteIfExists(diretorio.resolve(nome));
        } catch (IOException e) {
            log.warn("imagem.remocao.falhou arquivo={} motivo={}", nome, e.getMessage());
        }
    }
}
