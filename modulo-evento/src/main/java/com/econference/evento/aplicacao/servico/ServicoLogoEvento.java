package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoEnviarLogoEvento;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoObterLogoEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoLogoEvento implements CasoUsoEnviarLogoEvento, CasoUsoObterLogoEvento {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaUsuarioAtual usuarioAtual;
    private final ServicoArmazenamentoLogo armazenamentoLogo;

    @Override
    @Transactional
    public Evento enviarLogo(UUID eventoId, byte[] conteudo) {
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        Evento evento = repositorioEvento.buscarDoOrganizador(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Evento", eventoId));
        evento.verificarEditavel();

        String anterior = evento.getLogoCaminho();
        String novo = armazenamentoLogo.armazenar(conteudo);
        evento.definirLogo(novo);
        Evento salvo = repositorioEvento.salvar(evento);
        armazenamentoLogo.remover(anterior);
        return salvo;
    }

    @Override
    @Transactional(readOnly = true)
    public ArquivoLogo obterLogo(UUID eventoId) {
        Evento evento = repositorioEvento.buscarPorId(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Logo do evento", eventoId));
        String nome = evento.getLogoCaminho();
        if (nome == null) {
            throw new RecursoNaoEncontradoExcecao("Logo do evento", eventoId);
        }
        return new ArquivoLogo(armazenamentoLogo.ler(nome), ServicoArmazenamentoLogo.tipoMidia(nome));
    }
}
