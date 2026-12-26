package com.econference.autenticacao.adaptador.saida.identidade;

import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.seguranca.PrincipalUsuarioAutenticado;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.AutenticacaoExcecao;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AdaptadorUsuarioAtualSeguranca implements PortaUsuarioAtual {

    @Override
    public UsuarioAtual obterUsuarioAtual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !(autenticacao.getPrincipal() instanceof PrincipalUsuarioAutenticado principal)) {
            throw new AutenticacaoExcecao("Autenticação necessária");
        }
        Set<String> papeis = principal.getUser().getPapeis().stream()
                .map(PapelUsuario::name)
                .collect(Collectors.toSet());
        return new UsuarioAtual(principal.getUserId(), papeis);
    }
}
