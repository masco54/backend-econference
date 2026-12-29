package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarNoticias;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioNoticia;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.SituacaoNoticia;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServicoNoticia implements CasoUsoGerenciarNoticias {

    static final int LIMITE_CONTEUDO = 100_000;
    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final PortaRepositorioNoticia repositorioNoticia;
    private final PortaRepositorioImagemSite repositorioImagem;
    private final ServicoAcessoEvento acessoEvento;
    private final SanitizadorConteudoSite sanitizador;
    private final PortaUsuarioAtual usuarioAtual;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public PaginaNoticias listar(UUID eventoId, int pagina, int tamanho) {
        acessoEvento.exigirOrganizador(eventoId);
        return repositorioNoticia.listarDoEvento(eventoId, Math.max(pagina, 0),
                Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO_PAGINA));
    }

    @Override
    @Transactional(readOnly = true)
    public Noticia obter(UUID eventoId, UUID noticiaId) {
        acessoEvento.exigirOrganizador(eventoId);
        return buscar(eventoId, noticiaId);
    }

    @Override
    @Transactional
    public Noticia criar(UUID eventoId, ComandoNoticia comando) {
        acessoEvento.exigirOrganizador(eventoId);
        String conteudo = sanitizarConteudo(eventoId, comando.conteudo());
        validarCapa(eventoId, comando.capaImagemId());
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        return repositorioNoticia.salvar(
                Noticia.criar(eventoId, comando.titulo(), conteudo, comando.capaImagemId(), usuarioId));
    }

    @Override
    @Transactional
    public Noticia atualizar(UUID eventoId, UUID noticiaId, ComandoNoticia comando) {
        acessoEvento.exigirOrganizador(eventoId);
        Noticia noticia = buscar(eventoId, noticiaId);
        String conteudo = sanitizarConteudo(eventoId, comando.conteudo());
        validarCapa(eventoId, comando.capaImagemId());
        noticia.atualizar(comando.titulo(), conteudo, comando.capaImagemId());
        return repositorioNoticia.salvar(noticia);
    }

    @Override
    @Transactional
    public void excluir(UUID eventoId, UUID noticiaId) {
        acessoEvento.exigirOrganizador(eventoId);
        repositorioNoticia.excluir(buscar(eventoId, noticiaId));
    }

    /** Idempotente, inclusive em evento encerrado (SPEC-RN-19). Republicar mantém {@code publicadaEm}. */
    @Override
    @Transactional
    public Noticia publicar(UUID eventoId, UUID noticiaId) {
        acessoEvento.exigirOrganizador(eventoId);
        Noticia noticia = buscar(eventoId, noticiaId);
        if (noticia.getSituacao() == SituacaoNoticia.PUBLICADA) {
            return noticia;
        }
        noticia.publicar(Instant.now(relogio).truncatedTo(ChronoUnit.MICROS));
        log.info("noticia_publicada eventoId={}", eventoId);
        return repositorioNoticia.salvar(noticia);
    }

    @Override
    @Transactional
    public Noticia despublicar(UUID eventoId, UUID noticiaId) {
        acessoEvento.exigirOrganizador(eventoId);
        Noticia noticia = buscar(eventoId, noticiaId);
        noticia.despublicar();
        return repositorioNoticia.salvar(noticia);
    }

    private Noticia buscar(UUID eventoId, UUID noticiaId) {
        return repositorioNoticia.buscarDoEvento(eventoId, noticiaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Noticia", noticiaId));
    }

    private String sanitizarConteudo(UUID eventoId, String conteudo) {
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

    private boolean imagemDoEvento(UUID eventoId, String src) {
        UUID imagemId = UUID.fromString(src.substring(src.lastIndexOf('/') + 1));
        return repositorioImagem.existeDoEvento(imagemId, eventoId);
    }

    private void validarCapa(UUID eventoId, UUID capaImagemId) {
        if (capaImagemId != null && !repositorioImagem.existeDoEvento(capaImagemId, eventoId)) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "A capa deve ser uma imagem do próprio evento", null);
        }
    }
}
