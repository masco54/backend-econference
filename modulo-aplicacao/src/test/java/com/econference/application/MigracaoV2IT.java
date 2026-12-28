package com.econference.application;

import com.econference.EConferenceApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
@Transactional
class MigracaoV2IT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void criaTabelasDaV2NoSchemaEvento() {
        Integer tabelas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'evento' "
                        + "AND table_name IN ('enderecos_publicados', 'convites_organizador', 'inscricoes', "
                        + "'noticias', 'paginas', 'imagens_site', 'auditoria_equipe')",
                Integer.class);
        assertThat(tabelas).isEqualTo(7);
    }

    @Test
    void rejeitaVagasOcupadasAcimaDaQuantidade() {
        UUID modalidadeId = criarModalidade(2);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE evento.modalidades_inscricao SET vagas_ocupadas = 3 WHERE id = ?", modalidadeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejeitaSegundaInscricaoComMesmoEmailNoEvento() {
        UUID eventoId = criarEvento();
        UUID modalidadeId = criarModalidade(eventoId, 10);
        inserirInscricao(eventoId, modalidadeId, "ana@econference.test");

        assertThatThrownBy(() -> inserirInscricao(eventoId, modalidadeId, "ana@econference.test"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejeitaEnderecoPublicadoDuplicado() {
        UUID eventoA = criarEvento();
        UUID eventoB = criarEvento();
        jdbcTemplate.update("INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES ('congresso-2027', ?)", eventoA);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO evento.enderecos_publicados (endereco, evento_id) VALUES ('congresso-2027', ?)", eventoB))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void inserirInscricao(UUID eventoId, UUID modalidadeId, String email) {
        jdbcTemplate.update(
                "INSERT INTO evento.inscricoes (id, evento_id, modalidade_id, primeiro_nome, sobrenome, email, situacao, "
                        + "cobrado, aceite_privacidade_em, versao_politica, token_semente, hash_token, criado_em) "
                        + "VALUES (?, ?, ?, 'Ana', 'Silva', ?, 'CONFIRMADA', FALSE, now(), '1', ?, ?, now())",
                UUID.randomUUID(), eventoId, modalidadeId, email, hexAleatorio(), hexAleatorio());
    }

    private String hexAleatorio() {
        return UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
    }

    private UUID criarModalidade(int quantidade) {
        return criarModalidade(criarEvento(), quantidade);
    }

    private UUID criarModalidade(UUID eventoId, int quantidade) {
        UUID modalidadeId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO evento.modalidades_inscricao (id, evento_id, nome, tipo, preco, quantidade, ordem, ativa, criado_em, atualizado_em) "
                        + "VALUES (?, ?, 'Gratuita', 'GRATUITA', NULL, ?, 1, TRUE, now(), now())",
                modalidadeId, eventoId, quantidade);
        return modalidadeId;
    }

    private UUID criarEvento() {
        UUID organizadorId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO autenticacao.usuarios (id, email, hash_senha) VALUES (?, ?, 'hash')",
                organizadorId, "migracao-v2-" + organizadorId + "@econference.test");
        UUID eventoId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO evento.eventos (id, organizador_id, nome, tipo, status, criado_em, atualizado_em) "
                        + "VALUES (?, ?, 'Evento', 'CONGRESSO', 'RASCUNHO', now(), now())",
                eventoId, organizadorId);
        return eventoId;
    }
}
