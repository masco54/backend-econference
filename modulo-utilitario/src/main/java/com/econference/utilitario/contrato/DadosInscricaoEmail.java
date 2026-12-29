package com.econference.utilitario.contrato;

import java.time.Instant;

/**
 * Dados do e-mail de confirmacao de inscricao. O token bruto e montado no link de acompanhamento
 * pelo adaptador e nunca vai para log.
 */
public record DadosInscricaoEmail(String destinatario, String primeiroNome, String tituloEvento,
                                  String nomeModalidade, boolean modalidadePaga, Instant inicioEvento,
                                  Instant terminoEvento, String tokenBruto) {}
