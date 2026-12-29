package com.econference.evento.aplicacao.evento;

import java.util.UUID;

/** Evento interno publicado dentro da transaÃ§Ã£o da inscriÃ§Ã£o; o log sÃ³ Ã© emitido apÃ³s o commit. Sem dados pessoais. */
public record InscricaoConfirmada(UUID inscricaoId, UUID eventoId, UUID modalidadeId) {}
