package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoGerenciarPaginas;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioPagina;
import com.econference.evento.dominio.EnderecoPagina;
import com.econference.evento.dominio.EnderecoSite;
import com.econference.evento.dominio.Pagina;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.RecursoNaoEncontradoExcecao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoPagina implements CasoUsoGerenciarPaginas {

    private final PortaRepositorioPagina repositorioPagina;
    private final ServicoAcessoEvento acessoEvento;
    private final ValidadorConteudoSite validadorConteudo;
    private final PortaUsuarioAtual usuarioAtual;

    @Override
    @Transactional(readOnly = true)
    public List<Pagina> listar(UUID eventoId) {
        acessoEvento.exigirOrganizador(eventoId);
        return repositorioPagina.listarDoEvento(eventoId);
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina obter(UUID eventoId, UUID paginaId) {
        acessoEvento.exigirOrganizador(eventoId);
        return buscar(eventoId, paginaId);
    }

    @Override
    @Transactional
    public Pagina criar(UUID eventoId, ComandoPagina comando) {
        acessoEvento.exigirOrganizador(eventoId);
        String conteudo = validadorConteudo.sanitizarConteudo(eventoId, comando.conteudo());
        validadorConteudo.validarCapa(eventoId, comando.capaImagemId());
        String endereco = comando.endereco() == null
                ? gerarEndereco(eventoId, comando.titulo())
                : enderecoInformado(eventoId, null, comando.endereco());
        int ordem = comando.ordem() == null ? repositorioPagina.proximaOrdem(eventoId) : comando.ordem();
        UUID usuarioId = usuarioAtual.obterUsuarioAtual().id();
        return repositorioPagina.salvar(Pagina.criar(eventoId, comando.titulo(), conteudo,
                comando.capaImagemId(), endereco, ordem, usuarioId));
    }

    @Override
    @Transactional
    public Pagina atualizar(UUID eventoId, UUID paginaId, ComandoPagina comando) {
        acessoEvento.exigirOrganizador(eventoId);
        Pagina pagina = buscar(eventoId, paginaId);
        String conteudo = validadorConteudo.sanitizarConteudo(eventoId, comando.conteudo());
        validadorConteudo.validarCapa(eventoId, comando.capaImagemId());
        String endereco = comando.endereco() == null
                ? null
                : enderecoInformado(eventoId, pagina.getId(), comando.endereco());
        pagina.atualizar(comando.titulo(), conteudo, comando.capaImagemId(), endereco, comando.ordem());
        return repositorioPagina.salvar(pagina);
    }

    @Override
    @Transactional
    public void excluir(UUID eventoId, UUID paginaId) {
        acessoEvento.exigirOrganizador(eventoId);
        repositorioPagina.excluir(buscar(eventoId, paginaId));
    }

    private Pagina buscar(UUID eventoId, UUID paginaId) {
        return repositorioPagina.buscarDoEvento(eventoId, paginaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Pagina", paginaId));
    }

    /** Endereço informado: normalizado, validado (400), não reservado (409) e único no evento (409). */
    private String enderecoInformado(UUID eventoId, UUID excetoId, String bruto) {
        String endereco = EnderecoSite.normalizar(bruto);
        EnderecoPagina.exigirFormatoValido(endereco);
        if (repositorioPagina.existeEnderecoNoEvento(eventoId, endereco, excetoId)) {
            throw new ConflitoNegocioExcecao("ENDERECO_PAGINA_EM_USO", "Endereço já usado por outra página do evento");
        }
        return endereco;
    }

    private String gerarEndereco(UUID eventoId, String titulo) {
        String base = EnderecoPagina.sugerirBase(titulo);
        String candidato = base;
        int numero = 2;
        while (EnderecoPagina.reservado(candidato)
                || repositorioPagina.existeEnderecoNoEvento(eventoId, candidato, null)) {
            candidato = EnderecoPagina.comSufixo(base, numero++);
        }
        return candidato;
    }
}
