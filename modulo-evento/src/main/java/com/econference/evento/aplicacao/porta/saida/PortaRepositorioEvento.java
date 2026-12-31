package com.econference.evento.aplicacao.porta.saida;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaEventos;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortaRepositorioEvento {

    Evento salvar(Evento evento);

    Optional<Evento> buscarDoOrganizador(UUID eventoId, UUID organizadorId);

    Optional<Evento> buscarPorId(UUID eventoId);

    /** Carrega o evento com bloqueio pessimista até o fim da transação. */
    Optional<Evento> buscarPorIdComBloqueio(UUID eventoId);

    /** Bloqueio compartilhado (SPEC-DEC-05): inscriÃ§Ãµes travam o evento sem se bloquear entre si. */
    Optional<Evento> buscarPorIdComBloqueioCompartilhado(UUID eventoId);

    PaginaEventos listarDoOrganizador(UUID organizadorId, int pagina, int tamanho);

    /** Eventos em que o usuário é organizador ou tem convite ACEITO, sem duplicar. */
    PaginaEventos listarDoUsuario(UUID usuarioId, int pagina, int tamanho);

    boolean publicarSeRascunho(UUID eventoId, Instant publicadoEm);

    boolean encerrarSePublicado(UUID eventoId, Instant encerradoEm);

    List<UUID> listarIdsPublicadosVencidos(Instant agora);

    PaginaEventos listarRascunhosCriadosAntesDe(Instant limite, int pagina, int tamanho);

    boolean excluirSeRascunhoCriadoAntesDe(UUID eventoId, Instant limite);

    /** Grava o endereço em {@code enderecos_publicados}; endereço já ocupado vira 409 ENDERECO_INDISPONIVEL. */
    void reservarEndereco(UUID eventoId, String endereco);

    /** Evento PUBLICADO ou ENCERRADO que ocupa o endereço, se houver. */
    Optional<UUID> buscarEventoComEnderecoPublicado(String endereco);

    /** Ids de todos os eventos com o endereço, em qualquer status (mais recentes primeiro). */
    List<UUID> listarIdsComEnderecoSite(String endereco);
}
