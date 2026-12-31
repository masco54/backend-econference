package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoSitePublico;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioPagina;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.SituacaoInscricaoSite;
import com.econference.evento.dominio.SituacaoPagina;
import com.econference.evento.dominio.SitePublico;
import com.econference.evento.dominio.StatusEvento;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ServicoSitePublico implements CasoUsoSitePublico {

    private final PortaRepositorioEvento repositorioEvento;
    private final PortaRepositorioPagina repositorioPagina;
    private final ServicoAcessoEvento acessoEvento;
    private final Clock relogio;

    @Override
    @Transactional(readOnly = true)
    public SitePublico consultar(String enderecoInformado) {
        String endereco = EnderecoSite.normalizar(enderecoInformado);
        Evento evento = repositorioEvento.buscarEventoComEnderecoPublicado(endereco)
                .flatMap(repositorioEvento::buscarPorId)
                .filter(candidato -> candidato.getStatus() != StatusEvento.RASCUNHO)
                .or(() -> acessoEvento.buscarDoOrganizadorPorEnderecoSite(endereco))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Site", enderecoInformado));

        SituacaoInscricaoSite situacao = SituacaoInscricaoSite.calcular(
                evento.periodoInscricao(), evento.getStatus(), Instant.now(relogio));
        List<Pagina> paginas = repositorioPagina.listarDoEvento(evento.getId()).stream()
                .filter(pagina -> pagina.getSituacao() == SituacaoPagina.PUBLICADA)
                .toList();
        return new SitePublico(evento, situacao, paginas);
    }
}
