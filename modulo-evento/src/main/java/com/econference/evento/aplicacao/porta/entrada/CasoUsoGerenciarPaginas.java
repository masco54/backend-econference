package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Pagina;

import java.util.List;
import java.util.UUID;

public interface CasoUsoGerenciarPaginas {

    List<Pagina> listar(UUID eventoId);

    Pagina obter(UUID eventoId, UUID paginaId);

    Pagina criar(UUID eventoId, ComandoPagina comando);

    Pagina atualizar(UUID eventoId, UUID paginaId, ComandoPagina comando);

    void excluir(UUID eventoId, UUID paginaId);

    Pagina publicar(UUID eventoId, UUID paginaId);

    Pagina despublicar(UUID eventoId, UUID paginaId);

    /** Recebe todos os IDs de páginas do evento, na ordem desejada (SPEC-API-28). */
    List<Pagina> ordenar(UUID eventoId, List<UUID> paginaIds);

    /**
     * Endereço e ordem nulos: na criação, o endereço é gerado do título e a ordem vai para o fim;
     * na atualização, mantêm os atuais. Capa nula mantém a capa (SPEC-API-22 e 24).
     */
    record ComandoPagina(String titulo, String conteudo, UUID capaImagemId, String endereco, Integer ordem) {
    }
}
