package com.econference.evento.aplicacao.evento;

import java.time.Instant;
import java.util.UUID;

/** Evento interno publicado dentro da transaÃ§Ã£o da inscriÃ§Ã£o; o log sÃ³ Ã© emitido apÃ³s o commit. Traz dados pessoais em memoria para o envio do e-mail; o log usa apenas ids. */
public record InscricaoConfirmada(UUID inscricaoId, UUID eventoId, UUID modalidadeId, String email,
                                  String primeiroNome, String tokenSemente, String tituloEvento,
                                  String nomeModalidade, boolean modalidadePaga, Instant inicioEvento,
                                  Instant terminoEvento) {}
