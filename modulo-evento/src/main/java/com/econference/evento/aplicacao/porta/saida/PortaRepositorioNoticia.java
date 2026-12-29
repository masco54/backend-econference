package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.PaginaNoticias;

import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioNoticia {

    Noticia salvar(Noticia noticia);

    /** Busca sempre com {@code evento_id} (SPEC-SEG-02). */
    Optional<Noticia> buscarDoEvento(UUID eventoId, UUID noticiaId);

    PaginaNoticias listarDoEvento(UUID eventoId, int pagina, int tamanho);

    /** Só notícias {@code PUBLICADA}, por {@code publicadaEm} desc (SPEC-API-40). */
    PaginaNoticias listarPublicadasDoEvento(UUID eventoId, int pagina, int tamanho);

    void excluir(Noticia noticia);
}
