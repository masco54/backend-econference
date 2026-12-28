package com.econference.evento.dominio;

import com.econference.utilitario.dominio.EntidadeBase;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "modalidades_inscricao", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ModalidadeInscricao extends EntidadeBase {

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoModalidade tipo;

    @Column(name = "preco", precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "ordem", nullable = false)
    private int ordem;

    @Column(name = "ativa", nullable = false)
    private boolean ativa;

    /** Vagas já ocupadas por inscrições confirmadas; gerido pelo banco (SPEC-API-38, SPEC-DAD-03). */
    @Column(name = "vagas_ocupadas", insertable = false, updatable = false)
    private int vagasOcupadas;

    public static ModalidadeInscricao nova(UUID eventoId, DadosModalidade dados) {
        ModalidadeInscricao modalidade = new ModalidadeInscricao();
        modalidade.eventoId = eventoId;
        modalidade.aplicar(dados);
        return modalidade;
    }

    public void atualizar(DadosModalidade dados, boolean eventoPublicado) {
        if (eventoPublicado && !alteraSomenteAtivacaoEAumentaQuantidade(dados)) {
            throw new ConflitoNegocioExcecao("EVENTO_PUBLICADO_IMUTAVEL",
                    "Em evento publicado, a modalidade só aceita ativar, desativar ou aumentar a quantidade");
        }
        aplicar(dados);
    }

    private boolean alteraSomenteAtivacaoEAumentaQuantidade(DadosModalidade dados) {
        return Objects.equals(nome, dados.nome())
                && tipo == dados.tipo()
                && Objects.equals(preco, dados.preco())
                && ordem == dados.ordem()
                && dados.quantidade() >= quantidade;
    }

    private void aplicar(DadosModalidade dados) {
        this.nome = dados.nome();
        this.tipo = dados.tipo();
        this.preco = dados.preco();
        this.quantidade = dados.quantidade();
        this.ordem = dados.ordem();
        this.ativa = dados.ativa();
    }
}
