package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoDesignSite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoDesignSite.SecoesRequisicao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DesignSiteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DesignSiteResposta.SecoesResposta;
import com.econference.evento.dominio.DesignSite;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MapeadorDesignSite {

    private static final String CAMINHO_IMAGEM = "/api/v1/imagens/";

    public DesignSiteResposta paraResposta(DesignSite design) {
        UUID bannerId = design.getBannerImagemId();
        return new DesignSiteResposta(
                design.getCorPrimaria(),
                design.getCorSecundaria(),
                design.getCorTexto(),
                design.getCorFundo(),
                bannerId,
                bannerId == null ? null : CAMINHO_IMAGEM + bannerId,
                design.getBannerFocoX(),
                design.getBannerFocoY(),
                new SecoesResposta(
                        design.isMostrarSobre(),
                        design.isMostrarBotaoInscricao(),
                        design.isMostrarNoticias(),
                        design.isMostrarPaginas()),
                design.getTemplate());
    }

    public DesignSite paraDominio(RequisicaoDesignSite requisicao) {
        SecoesRequisicao secoes = requisicao.secoes() == null
                ? new SecoesRequisicao(true, true, true, true)
                : requisicao.secoes();
        return DesignSite.de(
                requisicao.corPrimaria(),
                requisicao.corSecundaria(),
                requisicao.corTexto(),
                requisicao.corFundo(),
                requisicao.bannerImagemId(),
                requisicao.bannerFocoX(),
                requisicao.bannerFocoY(),
                secoes.sobre(),
                secoes.botaoInscricao(),
                secoes.noticias(),
                secoes.paginas(),
                requisicao.template());
    }
}
