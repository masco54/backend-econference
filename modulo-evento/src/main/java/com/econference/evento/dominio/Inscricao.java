package com.econference.evento.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** NÃ£o estende EntidadeBase: a tabela V2 nÃ£o tem {@code atualizado_em}. */
@Entity
@Table(name = "inscricoes", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Inscricao {

    public enum Situacao {
        CONFIRMADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "modalidade_id", nullable = false, updatable = false)
    private UUID modalidadeId;

    @Column(name = "primeiro_nome", nullable = false, length = 50)
    private String primeiroNome;

    @Column(name = "sobrenome", nullable = false, length = 50)
    private String sobrenome;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false, length = 20)
    private Situacao situacao;

    @Column(name = "valor", precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "cobrado", nullable = false)
    private boolean cobrado;

    @Column(name = "aceite_privacidade_em", nullable = false)
    private Instant aceitePrivacidadeEm;

    @Column(name = "versao_politica", nullable = false, length = 20)
    private String versaoPolitica;

    @Column(name = "token_semente", nullable = false, length = 64)
    private String tokenSemente;

    @Column(name = "hash_token", nullable = false, unique = true, length = 64)
    private String hashToken;

    @Column(name = "email_enviado_em")
    private Instant emailEnviadoEm;

    /** InscriÃ§Ã£o nasce CONFIRMADA e sem cobrança (SPEC-RN-26): paga grava o preÃ§o como valor. */
    public static Inscricao confirmar(UUID eventoId, ModalidadeInscricao modalidade, String primeiroNome,
                                      String sobrenome, String email, Instant aceitoEm, String versaoPolitica,
                                      TokenInscricao token) {
        Inscricao inscricao = new Inscricao();
        inscricao.eventoId = eventoId;
        inscricao.modalidadeId = modalidade.getId();
        inscricao.primeiroNome = primeiroNome;
        inscricao.sobrenome = sobrenome;
        inscricao.email = email;
        inscricao.situacao = Situacao.CONFIRMADA;
        inscricao.valor = modalidade.getTipo() == TipoModalidade.PAGA ? modalidade.getPreco() : null;
        inscricao.cobrado = false;
        inscricao.aceitePrivacidadeEm = aceitoEm;
        inscricao.versaoPolitica = versaoPolitica;
        inscricao.tokenSemente = token.semente();
        inscricao.hashToken = token.hash();
        inscricao.criadoEm = aceitoEm;
        return inscricao;
    }
}
