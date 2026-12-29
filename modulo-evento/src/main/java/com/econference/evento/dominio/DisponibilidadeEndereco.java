package com.econference.evento.dominio;

/** Resultado da consulta de disponibilidade; {@code motivo} é {@code null} quando o endereço está disponível. */
public record DisponibilidadeEndereco(String endereco, String motivo) {

    public boolean disponivel() {
        return motivo == null;
    }
}
