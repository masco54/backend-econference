package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.Inscricao;
import com.econference.evento.dominio.ModalidadeInscricao;

import java.util.List;
import java.util.UUID;

public interface CasoUsoInscricao {

    /** Inscreve sem login (SPEC-API-31). Erros de perÃ­odo, e-mail, modalidade e vaga viram {@code ConflitoNegocioExcecao}. */
    Resultado inscrever(String endereco, ComandoInscricao comando);

    /** Consulta pelo token do link (SPEC-API-32). Token desconhecido vira {@code RecursoNaoEncontradoExcecao}. */
    Detalhe consultar(String token);

    /** Lista paginada dos inscritos (SPEC-API-33). Principal e convidado veem; não membro recebe 404. */
    PaginaInscritos listarInscritos(UUID eventoId, int pagina, int tamanho);

    /** Dados do CSV de inscritos (SPEC-API-34): o evento dá o nome do arquivo. */
    Exportacao exportarInscritos(UUID eventoId);

    record ComandoInscricao(UUID modalidadeId, String primeiroNome, String sobrenome, String email,
                            boolean aceitePrivacidade) {}

    record Resultado(Inscricao inscricao, ModalidadeInscricao modalidade, boolean jaInscrito) {}

    record Detalhe(Inscricao inscricao, ModalidadeInscricao modalidade, Evento evento) {}

    record InscritoResumo(Inscricao inscricao, String modalidadeNome) {}

    record PaginaInscritos(List<InscritoResumo> itens, int pagina, int tamanho, long totalItens, int totalPaginas) {}

    record Exportacao(Evento evento, List<InscritoResumo> inscritos) {}
}
