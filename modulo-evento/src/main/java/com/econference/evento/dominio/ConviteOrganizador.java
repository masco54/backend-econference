package com.econference.evento.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "convites_organizador", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConviteOrganizador {

    private static final Duration PRAZO = Duration.ofDays(7);

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false, length = 20)
    private SituacaoConvite situacao;

    @Column(name = "hash_token", nullable = false, length = 64)
    private String hashToken;

    @Column(name = "convidado_em", nullable = false)
    private Instant convidadoEm;

    @Column(name = "enviado_em", nullable = false)
    private Instant enviadoEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "aceito_em")
    private Instant aceitoEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;

    public static ConviteOrganizador novo(UUID eventoId, String email, String hashToken, Instant agora) {
        ConviteOrganizador convite = new ConviteOrganizador();
        convite.id = UUID.randomUUID();
        convite.eventoId = eventoId;
        convite.email = email;
        convite.situacao = SituacaoConvite.PENDENTE;
        convite.hashToken = hashToken;
        convite.convidadoEm = agora;
        convite.enviadoEm = agora;
        convite.expiraEm = agora.plus(PRAZO);
        return convite;
    }

    /** Reaproveita convite revogado ou expirado, com novo token e novo prazo. */
    public void reconvidar(String hashToken, Instant agora) {
        this.situacao = SituacaoConvite.PENDENTE;
        this.hashToken = hashToken;
        this.usuarioId = null;
        this.convidadoEm = agora;
        this.enviadoEm = agora;
        this.expiraEm = agora.plus(PRAZO);
        this.aceitoEm = null;
        this.revogadoEm = null;
    }

    /** Vincula o convite à conta que aceitou; o aceite é definitivo. */
    public void aceitar(UUID usuarioId, Instant agora) {
        this.situacao = SituacaoConvite.ACEITO;
        this.usuarioId = usuarioId;
        this.aceitoEm = agora;
    }

    public void revogar(Instant agora) {
        this.situacao = SituacaoConvite.REVOGADO;
        this.revogadoEm = agora;
    }

    /** Situação exibida: EXPIRADO é derivado do prazo ou do encerramento do evento, não gravado. */
    public SituacaoConviteExibida situacaoEm(Instant agora, boolean eventoEncerrado) {
        if (situacao == SituacaoConvite.ACEITO) {
            return SituacaoConviteExibida.ACEITO;
        }
        if (situacao == SituacaoConvite.REVOGADO) {
            return SituacaoConviteExibida.REVOGADO;
        }
        if (eventoEncerrado || !expiraEm.isAfter(agora)) {
            return SituacaoConviteExibida.EXPIRADO;
        }
        return SituacaoConviteExibida.PENDENTE;
    }
}
