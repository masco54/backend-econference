package com.econference.application;

import com.econference.EConferenceApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@Transactional
class MigracaoV1IT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void criaSchemasEsperadosEAsTabelasDoModuloEvento() {
        Integer tabelas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema IN ('autenticacao', 'evento') "
                        + "AND table_name IN ('usuarios', 'sessoes_usuario', 'eventos', 'modalidades_inscricao')",
                Integer.class);
        assertThat(tabelas).isEqualTo(4);
    }

    @Test
    void rejeitaModalidadePagaSemPreco() {
        UUID eventoId = criarEvento();

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO evento.modalidades_inscricao (id, evento_id, nome, tipo, preco, quantidade, ordem, ativa, criado_em, atualizado_em) "
                        + "VALUES (?, ?, 'Paga', 'PAGA', NULL, 10, 1, TRUE, now(), now())",
                UUID.randomUUID(), eventoId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void rejeitaQuantidadeZero() {
        UUID eventoId = criarEvento();

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO evento.modalidades_inscricao (id, evento_id, nome, tipo, preco, quantidade, ordem, ativa, criado_em, atualizado_em) "
                        + "VALUES (?, ?, 'Gratuita', 'GRATUITA', NULL, 0, 1, TRUE, now(), now())",
                UUID.randomUUID(), eventoId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    private UUID criarEvento() {
        UUID organizadorId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, email, hash_senha) VALUES (?, ?, 'hash')",
                organizadorId, "migracao-" + organizadorId + "@econference.test");
        UUID eventoId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO evento.eventos (id, organizador_id, nome, tipo, status, criado_em, atualizado_em) "
                        + "VALUES (?, ?, 'Evento', 'CONGRESSO', 'RASCUNHO', now(), now())",
                eventoId, organizadorId);
        return eventoId;
    }
}
