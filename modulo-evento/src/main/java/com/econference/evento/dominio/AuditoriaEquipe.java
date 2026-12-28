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

import java.time.Instant;
import java.util.UUID;

/** Registro append-only da equipe (DAD-11). Sem FK: sobrevive a exclusões. */
@Entity
@Table(name = "auditoria_equipe", schema = "evento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditoriaEquipe {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "convite_id", nullable = false, updatable = false)
    private UUID conviteId;

    @Column(name = "ator_usuario_id", nullable = false, updatable = false)
    private UUID atorUsuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao", nullable = false, length = 20, updatable = false)
    private AcaoAuditoriaEquipe acao;

    @Column(name = "email_alvo", nullable = false, length = 255, updatable = false)
    private String emailAlvo;

    @Column(name = "ocorrido_em", nullable = false, updatable = false)
    private Instant ocorridoEm;

    public static AuditoriaEquipe registrar(UUID eventoId, UUID conviteId, UUID atorUsuarioId,
                                            AcaoAuditoriaEquipe acao, String emailAlvo, Instant ocorridoEm) {
        AuditoriaEquipe registro = new AuditoriaEquipe();
        registro.id = UUID.randomUUID();
        registro.eventoId = eventoId;
        registro.conviteId = conviteId;
        registro.atorUsuarioId = atorUsuarioId;
        registro.acao = acao;
        registro.emailAlvo = emailAlvo;
        registro.ocorridoEm = ocorridoEm;
        return registro;
    }
}
