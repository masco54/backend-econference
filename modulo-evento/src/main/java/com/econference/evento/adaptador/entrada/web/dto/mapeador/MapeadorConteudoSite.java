package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.requisicao.RequisicaoConteudoSite;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ConteudoSiteResposta;
import com.econference.evento.dominio.ConteudoSite;
import org.springframework.stereotype.Component;

@Component
public class MapeadorConteudoSite {

    public ConteudoSiteResposta paraResposta(ConteudoSite conteudo) {
        return new ConteudoSiteResposta(
                conteudo.getHeadline(),
                conteudo.getSubheadline(),
                conteudo.getSobre(),
                conteudo.getObjetivos(),
                conteudo.getContatoEmail(),
                conteudo.getContatoTelefone(),
                conteudo.getMetaDescricao(),
                conteudo.getRodape());
    }

    public ConteudoSite paraDominio(RequisicaoConteudoSite requisicao) {
        return ConteudoSite.de(
                requisicao.headline(),
                requisicao.subheadline(),
                requisicao.sobre(),
                requisicao.objetivos(),
                requisicao.contatoEmail(),
                requisicao.contatoTelefone(),
                requisicao.metaDescricao(),
                requisicao.rodape());
    }
}
