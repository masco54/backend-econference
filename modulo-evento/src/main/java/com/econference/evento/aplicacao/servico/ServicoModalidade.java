package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarModalidades;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.dominio.DadosModalidade;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoModalidade implements CasoUsoGerenciarModalidades {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioModalidade repositorioModalidade;
    private final PortaUsuarioAtual usuarioAtual;

    @Override
    @Transactional(readOnly = true)
    public List<ModalidadeInscricao> listar(UUID eventoId) {
        buscarEventoDoOrganizador(eventoId);
        return repositorioModalidade.listarDoEvento(eventoId);
    }

    @Override
    @Transactional
    public ModalidadeInscricao criar(UUID eventoId, DadosModalidade dados) {
        Evento evento = buscarEventoDoOrganizador(eventoId);
        evento.verificarModalidadeCriavel(dados.ativa());
        return repositorioModalidade.salvar(ModalidadeInscricao.nova(eventoId, dados));
    }

    @Override
    @Transactional
    public ModalidadeInscricao atualizar(UUID eventoId, UUID modalidadeId, DadosModalidade dados) {
        Evento evento = buscarEventoDoOrganizador(eventoId);
        evento.verificarModalidadeAlteravel();
        ModalidadeInscricao modalidade = repositorioModalidade.buscarDoEvento(modalidadeId, eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Modalidade", modalidadeId));
        modalidade.atualizar(dados, evento.isPublicado());
        return repositorioModalidade.salvar(modalidade);
    }

    private Evento buscarEventoDoOrganizador(UUID eventoId) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        return repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
    }
}
