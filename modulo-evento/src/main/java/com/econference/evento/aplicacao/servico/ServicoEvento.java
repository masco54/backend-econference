package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoAtualizarEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoConsultarEventos;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoCriarRascunhoEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.ConfiguracaoBasicaEvento;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ItemMeusEventos;
import com.econference.evento.dominio.PaginaEventos;
import com.econference.evento.dominio.PaginaMeusEventos;
import com.econference.evento.dominio.PapelNoEvento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.contrato.PortaUsuarioAtual.UsuarioAtual;
import com.econference.utilitario.excecao.AcessoNegadoExcecao;
import com.econference.utilitario.excecao.NegocioExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoEvento implements CasoUsoCriarRascunhoEvento, CasoUsoConsultarEventos, CasoUsoAtualizarEvento {

    static final int TAMANHO_PADRAO = 20;
    static final int TAMANHO_MAXIMO = 50;
    private static final String PAPEL_ORGANIZADOR = "ORGANIZADOR";

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaUsuarioAtual usuarioAtual;
    private final ServicoAcessoEvento acessoEvento;
    private final Clock relogio;

    @Override
    @Transactional
    public Evento criarRascunho(ComandoCriarRascunho comando) {
        UsuarioAtual usuario = usuarioAtual.obterUsuarioAtual();
        if (!usuario.papeis().contains(PAPEL_ORGANIZADOR)) {
            throw new AcessoNegadoExcecao("Apenas organizadores podem criar eventos");
        }

        Evento evento = repositorioEvento.salvar(
                Evento.novoRascunho(usuario.id(), comando.nome(), comando.tipo(), comando.formato()));
        log.info("evento.rascunho.criado origem=GESTAO eventoId={} instante={}",
                evento.getId(), Instant.now(relogio));
        return evento;
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaMeusEventos listarMeusEventos(int pagina, int tamanho) {
        if (pagina < 0) {
            throw new NegocioExcecao("A página deve ser maior ou igual a zero");
        }
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
            throw new NegocioExcecao("O tamanho da página deve estar entre 1 e " + TAMANHO_MAXIMO);
        }
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        PaginaEventos resultado = repositorioEvento.listarDoUsuario(usuarioId, pagina, tamanho);
        List<ItemMeusEventos> itens = resultado.itens().stream()
                .map(evento -> new ItemMeusEventos(evento, usuarioId.equals(evento.getOrganizadorId())
                        ? PapelNoEvento.PRINCIPAL
                        : PapelNoEvento.CONVIDADO))
                .toList();
        return new PaginaMeusEventos(itens, resultado.pagina(), resultado.tamanho(),
                resultado.totalItens(), resultado.totalPaginas());
    }

    @Override
    @Transactional(readOnly = true)
    public Evento obterMeuEvento(UUID eventoId) {
        return acessoEvento.exigirOrganizador(eventoId);
    }

    @Override
    @Transactional
    public Evento atualizarConfiguracaoBasica(UUID eventoId, ConfiguracaoBasicaEvento configuracao) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        evento.substituirConfiguracaoBasica(configuracao);
        return repositorioEvento.salvar(evento);
    }
}
