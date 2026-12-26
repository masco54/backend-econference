package com.econference.evento.dominio;

import com.econference.utilitario.excecao.NegocioExcecao;

import java.math.BigDecimal;

public record DadosModalidade(
        String nome,
        TipoModalidade tipo,
        BigDecimal preco,
        int quantidade,
        int ordem,
        boolean ativa) {

    public DadosModalidade {
        if (tipo == TipoModalidade.GRATUITA && preco != null) {
            throw new NegocioExcecao("Modalidade gratuita não pode ter preço");
        }
        if (tipo == TipoModalidade.PAGA) {
            if (preco == null || preco.signum() <= 0) {
                throw new NegocioExcecao("Modalidade paga exige preço maior que zero");
            }
            if (preco.stripTrailingZeros().scale() > 2) {
                throw new NegocioExcecao("O preço deve ter no máximo duas casas decimais");
            }
            preco = preco.setScale(2);
        }
    }
}
