package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Regras de conteúdo e capa compartilhadas por notícias e páginas (SPEC-DEC-15, SPEC-API-15 e 22). */
@Component
@RequiredArgsConstructor
class ValidadorConteudoSite {

    static final int LIMITE_CONTEUDO = 100_000;

    private final PortaRepositorioImagemSite repositorioImagem;
    private final SanitizadorConteudoSite sanitizador;

    String sanitizarConteudo(UUID eventoId, String conteudo) {
        String limpo = sanitizador.sanitizar(conteudo, src -> imagemDoEvento(eventoId, src));
        if (limpo.replaceAll("<[^>]*>", "").isBlank() && !limpo.contains("<img")) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "O conteúdo é obrigatório", null);
        }
        if (limpo.length() > LIMITE_CONTEUDO) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    "O conteúdo excede 100.000 caracteres após a sanitização", null);
        }
        return limpo;
    }

    void validarCapa(UUID eventoId, UUID capaImagemId) {
        if (capaImagemId != null && !repositorioImagem.existeDoEvento(capaImagemId, eventoId)) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "A capa deve ser uma imagem do próprio evento", null);
        }
    }

    private boolean imagemDoEvento(UUID eventoId, String src) {
        UUID imagemId = UUID.fromString(src.substring(src.lastIndexOf('/') + 1));
        return repositorioImagem.existeDoEvento(imagemId, eventoId);
    }
}
