package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.Pagina;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioPagina {

    Pagina salvar(Pagina pagina);

    /** Busca sempre com {@code evento_id} (SPEC-SEG-02). */
    Optional<Pagina> buscarDoEvento(UUID eventoId, UUID paginaId);

    /** Por {@code ordem} e depois {@code criadoEm} (SPEC-API-21). */
    List<Pagina> listarDoEvento(UUID eventoId);

    /** Página publicada do evento pelo endereço (SPEC-API-42). */
    Optional<Pagina> buscarPublicadaPorEndereco(UUID eventoId, String endereco);

    /** Verifica o endereço entre as páginas do evento, ignorando a página {@code excetoId} (pode ser nula). */
    boolean existeEnderecoNoEvento(UUID eventoId, String endereco, UUID excetoId);

    /** Próxima posição no fim da lista (maior ordem + 1, ou 0 se não houver páginas). */
    int proximaOrdem(UUID eventoId);

    void excluir(Pagina pagina);

    /** Serializa a reordenação do evento. Bloqueia as linhas de páginas do evento até o fim da transação. */
    void bloquearPaginasDoEvento(UUID eventoId);
}
