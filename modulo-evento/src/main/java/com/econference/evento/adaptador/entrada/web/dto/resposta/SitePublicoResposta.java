package com.econference.evento.adaptador.entrada.web.dto.resposta;

import java.time.Instant;
import java.util.List;

/** Schema {@code Site} (SPEC §8.3, API-30). Não expõe equipe nem inscritos. */
public record SitePublicoResposta(
        String enderecoSite,
        String temaSite,
        String statusEvento,
        String nome,
        String titulo,
        String sigla,
        String tema,
        String tipo,
        String formato,
        Instant dataInicio,
        Instant dataTermino,
        String localNome,
        String localEndereco,
        String logoUrl,
        InscricaoResposta inscricao,
        List<PaginaMenuResposta> paginas,
        DesignSiteResposta design,
        ConteudoSiteResposta conteudo) {

    public record InscricaoResposta(
            String situacao,
            Instant inicio,
            Instant termino,
            Instant prorrogacao,
            Instant encerramentoEfetivo) {}

    public record PaginaMenuResposta(String endereco, String titulo, int ordem) {}
}
