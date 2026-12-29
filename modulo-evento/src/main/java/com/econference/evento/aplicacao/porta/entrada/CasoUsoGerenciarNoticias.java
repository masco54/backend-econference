package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.PaginaNoticias;

import java.util.UUID;

public interface CasoUsoGerenciarNoticias {

    PaginaNoticias listar(UUID eventoId, int pagina, int tamanho);

    Noticia obter(UUID eventoId, UUID noticiaId);

    Noticia criar(UUID eventoId, ComandoNoticia comando);

    Noticia atualizar(UUID eventoId, UUID noticiaId, ComandoNoticia comando);

    void excluir(UUID eventoId, UUID noticiaId);

    /** Idempotente; {@code publicadaEm} mantém a primeira publicação (SPEC-API-19). */
    Noticia publicar(UUID eventoId, UUID noticiaId);

    /** Idempotente (SPEC-API-20). */
    Noticia despublicar(UUID eventoId, UUID noticiaId);

    /** {@code capaImagemId} nulo mantém a capa atual na atualização (SPEC-API-17). */
    record ComandoNoticia(String titulo, String conteudo, UUID capaImagemId) {
    }
}
