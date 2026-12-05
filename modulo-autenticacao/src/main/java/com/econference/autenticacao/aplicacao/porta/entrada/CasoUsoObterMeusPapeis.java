package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.PapelUsuario;

import java.util.Set;
import java.util.UUID;

public interface CasoUsoObterMeusPapeis {

    Set<PapelUsuario> getRoles(UUID userId);
}
