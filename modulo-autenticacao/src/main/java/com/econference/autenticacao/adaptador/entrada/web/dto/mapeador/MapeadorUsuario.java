package com.econference.autenticacao.adaptador.entrada.web.dto.mapeador;

import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaLogin;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaUsuario;
import com.econference.autenticacao.adaptador.entrada.web.dto.resposta.RespostaUsuarioPublico;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;

import java.util.Set;
import java.util.stream.Collectors;

public class MapeadorUsuario {

    private MapeadorUsuario() {
    }

    public static RespostaUsuario toUserResponse(Usuario user) {
        return new RespostaUsuario(
                user.getId(),
                user.getPrimeiroNome(),
                user.getSobrenome(),
                user.getEmail(),
                user.getTelefone(),
                user.isEmailVerificado(),
                mapPapeis(user.getPapeis())
        );
    }

    public static RespostaLogin toLoginResponse(Usuario user) {
        return new RespostaLogin(
                user.getId(),
                user.getPrimeiroNome(),
                user.getSobrenome(),
                user.getEmail(),
                mapPapeis(user.getPapeis())
        );
    }

    public static RespostaUsuarioPublico toPublicUserResponse(Usuario user) {
        return new RespostaUsuarioPublico(
                user.getId(),
                user.getPrimeiroNome(),
                user.getSobrenome(),
                mapPapeis(user.getPapeis())
        );
    }

    private static Set<String> mapPapeis(Set<PapelUsuario> papeis) {
        return papeis.stream()
                .map(PapelUsuario::name)
                .collect(Collectors.toSet());
    }
}
