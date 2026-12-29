package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoEnviarImagemSite;
import com.econference.evento.aplicacao.porta.entrada.CasoUsoObterImagemSite;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioImagemSite;
import com.econference.evento.dominio.FormatoImagem;
import com.econference.evento.dominio.ImagemSite;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ArquivoInvalidoExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoImagemSite implements CasoUsoEnviarImagemSite, CasoUsoObterImagemSite {

    private final PortaRepositorioImagemSite repositorioImagem;
    private final ServicoAcessoEvento acessoEvento;
    private final ServicoArmazenamentoImagem armazenamentoImagem;
    private final PortaUsuarioAtual usuarioAtual;

    @Override
    @Transactional
    public ImagemSite enviarImagem(UUID eventoId, byte[] conteudo) {
        acessoEvento.exigirOrganizador(eventoId);
        FormatoImagem formato = FormatoImagem.detectar(conteudo)
                .orElseThrow(() -> new ArquivoInvalidoExcecao("IMAGEM_TIPO_INVALIDO", "A imagem deve ser PNG, JPEG ou WebP"));
        String arquivo = armazenamentoImagem.armazenar(conteudo, formato);
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        return repositorioImagem.salvar(
                ImagemSite.registrar(eventoId, arquivo, formato.tipoMidia(), conteudo.length, usuarioId));
    }

    @Override
    @Transactional(readOnly = true)
    public ArquivoImagem obterImagem(UUID imagemId) {
        ImagemSite imagem = repositorioImagem.buscarPorId(imagemId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Imagem", imagemId));
        return new ArquivoImagem(armazenamentoImagem.ler(imagem.getArquivo()), imagem.getTipoMidia());
    }
}
