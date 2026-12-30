package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoSiteEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.evento.dominio.ConteudoSite;
import com.econference.evento.dominio.DesignSite;
import com.econference.evento.dominio.DisponibilidadeEndereco;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.ImagemSite;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoSiteEvento implements CasoUsoSiteEvento {

    static final long LIMITE_BANNER_BYTES = 5L * 1024 * 1024;

    private final ServicoAcessoEvento acessoEvento;
    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioImagemSite repositorioImagem;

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

    @Override
    @Transactional(readOnly = true)
    public DesignSite consultarDesign(UUID eventoId) {
        return acessoEvento.exigirOrganizador(eventoId).getDesign();
    }

    @Override
    @Transactional
    public Evento definirDesign(UUID eventoId, DesignSite design) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        validarBanner(eventoId, design.getBannerImagemId());
        evento.definirDesign(design);
        return repositorioEvento.salvar(evento);
    }

    @Override
    @Transactional(readOnly = true)
    public ConteudoSite consultarConteudo(UUID eventoId) {
        return acessoEvento.exigirOrganizador(eventoId).conteudoOuVazio();
    }

    @Override
    @Transactional
    public Evento definirConteudo(UUID eventoId, ConteudoSite conteudo) {
        Evento evento = acessoEvento.exigirOrganizadorComBloqueio(eventoId);
        evento.definirConteudo(conteudo);
        return repositorioEvento.salvar(evento);
    }

    private void validarBanner(UUID eventoId, UUID bannerImagemId) {
        if (bannerImagemId == null) {
            return;
        }
        ImagemSite imagem = repositorioImagem.buscarPorId(bannerImagemId)
                .filter(candidata -> candidata.getEventoId().equals(eventoId))
                .orElseThrow(() -> new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                        "O banner deve ser uma imagem do próprio evento", null));
        if (imagem.getTamanho() > LIMITE_BANNER_BYTES) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "O banner excede o limite de 5 MB", null);
        }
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
