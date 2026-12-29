package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoSiteEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.dominio.DisponibilidadeEndereco;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoSiteEvento implements CasoUsoSiteEvento {

    private final ServicoAcessoEvento acessoEvento;
    private final PortaRepositorioEvento repositorioEvento;

    @Override
    @Transactional
    public Evento definirEndereco(UUID eventoId, String enderecoInformado) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        evento.definirEndereco(enderecoInformado);
        String endereco = evento.getEnderecoSite();
        if (endereco != null) {
            if (evento.isPublicado()) {
                repositorioEvento.reservarEndereco(eventoId, endereco);
            } else if (ocupadoPorOutroEvento(endereco, eventoId)) {
                throw new ConflitoNegocioExcecao("ENDERECO_INDISPONIVEL", "Endereço já está em uso por outro evento");
            }
        }
        return repositorioEvento.salvar(evento);
    }

    @Override
    @Transactional(readOnly = true)
    public DisponibilidadeEndereco verificarDisponibilidade(UUID eventoId, String enderecoInformado) {
        acessoEvento.exigirOrganizador(eventoId);
        String endereco = EnderecoSite.normalizar(enderecoInformado);
        String motivo = EnderecoSite.motivoRecusa(endereco);
        if (motivo == null && ocupadoPorOutroEvento(endereco, eventoId)) {
            motivo = EnderecoSite.MOTIVO_EM_USO;
        }
        return new DisponibilidadeEndereco(endereco, motivo);
    }

    @Override
    @Transactional(readOnly = true)
    public String sugerirEndereco(UUID eventoId) {
        Evento evento = acessoEvento.exigirOrganizador(eventoId);
        String base = EnderecoSite.sugerirBase(evento.getNome());
        String candidato = base;
        for (int sufixo = 2; !disponivel(candidato, eventoId); sufixo++) {
            candidato = EnderecoSite.comSufixo(base, sufixo);
        }
        return candidato;
    }

    private boolean disponivel(String endereco, UUID eventoId) {
        return EnderecoSite.motivoRecusa(endereco) == null && !ocupadoPorOutroEvento(endereco, eventoId);
    }

    private boolean ocupadoPorOutroEvento(String endereco, UUID eventoId) {
        return repositorioEvento.buscarEventoComEnderecoPublicado(endereco)
                .filter(dono -> !dono.equals(eventoId))
                .isPresent();
    }
}
