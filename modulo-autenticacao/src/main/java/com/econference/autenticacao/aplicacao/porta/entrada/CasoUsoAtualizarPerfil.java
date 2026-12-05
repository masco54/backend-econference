package com.econference.autenticacao.aplicacao.porta.entrada;

import com.econference.autenticacao.dominio.Usuario;

import java.util.UUID;

public interface CasoUsoAtualizarPerfil {

    Usuario atualizarPerfil(UUID usuarioAutenticadoId, UUID usuarioAlvoId, String primeiroNome, String sobrenome, String telefone);
}
