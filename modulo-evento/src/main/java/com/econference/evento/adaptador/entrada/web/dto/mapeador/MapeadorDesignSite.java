package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoDesignSite;
import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoDesignSite.SecaoRequisicao;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DesignSiteResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.DesignSiteResposta.SecaoResposta;
import com.econference.evento.dominio.DesignSite;
import com.econference.evento.dominio.DesignSite.Secao;
import org.springframework.stereotype.Component;

import java.util.List;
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
                design.listarSecoes().stream()
                        .map(secao -> new SecaoResposta(secao.chave(), secao.ativa(), secao.ordem()))
                        .toList(),
                design.getTemplate());
    }

    public DesignSite paraDominio(RequisicaoDesignSite requisicao) {
        return DesignSite.de(
                requisicao.corPrimaria(),
                requisicao.corSecundaria(),
                requisicao.corTexto(),
                requisicao.corFundo(),
                requisicao.bannerImagemId(),
                requisicao.bannerFocoX(),
                requisicao.bannerFocoY(),
                paraSecoes(requisicao.secoes()),
                requisicao.template());
    }

    /** Sem seções informadas, todas as quatro ficam ativas na ordem padrão (SPEC-API-50). */
    private List<Secao> paraSecoes(List<SecaoRequisicao> secoes) {
        if (secoes == null) {
            return DesignSite.SECOES_PADRAO;
        }
        return secoes.stream()
                .map(secao -> secao == null ? null : new Secao(secao.chave(), secao.ativa(), secao.ordem()))
                .toList();
    }
}
