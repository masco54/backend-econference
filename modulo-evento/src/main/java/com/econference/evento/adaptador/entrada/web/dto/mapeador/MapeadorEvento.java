package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ChecklistResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ChecklistResposta.ItemChecklistResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResumoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaEventosResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PeriodoInscricaoResposta;
import com.econference.evento.dominio.ChecklistPublicacao;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaEventos;
import com.econference.evento.dominio.PaginaMeusEventos;
import com.econference.evento.dominio.PapelNoEvento;
import com.econference.evento.dominio.PeriodoInscricao;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MapeadorEvento {

    private static final String TEMA_SITE_PADRAO = "PADRAO";

    private final PortaUsuarioAtual usuarioAtual;

    public EventoResposta paraResposta(Evento evento) {
        PapelNoEvento papel = usuarioAtual.obterUsuarioAtual().id().equals(evento.getOrganizadorId())
                ? PapelNoEvento.PRINCIPAL
                : PapelNoEvento.CONVIDADO;
        return new EventoResposta(
                evento.getId(),
                evento.getNome(),
                evento.getTitulo(),
                evento.getSigla(),
                evento.getTema(),
                evento.getTipo().name(),
                formato(evento),
                evento.getStatus().name(),
                evento.getDataInicioUtc(),
                evento.getDataTerminoUtc(),
                evento.getLocalNome(),
                evento.getLocalEndereco(),
                urlLogo(evento),
                evento.getPublicadoEm(),
                evento.getEncerradoEm(),
                evento.getCriadoEm(),
                evento.getAtualizadoEm(),
                TEMA_SITE_PADRAO,
                evento.getEnderecoSite(),
                papel.name());
    }

    public ChecklistResposta paraChecklistResposta(ChecklistPublicacao checklist) {
        List<ItemChecklistResposta> itens = checklist.itens().stream()
                .map(item -> new ItemChecklistResposta(item.codigo(), item.concluido(), item.mensagem()))
                .toList();
        return new ChecklistResposta(checklist.completo(), itens);
    }

    public PaginaEventosResposta paraPaginaResposta(PaginaEventos pagina) {
        List<EventoResumoResposta> itens = pagina.itens().stream()
                .map(evento -> new EventoResumoResposta(
                        evento.getId(),
                        evento.getNome(),
                        evento.getTitulo(),
                        evento.getTipo().name(),
                        formato(evento),
                        evento.getStatus().name(),
                        evento.getDataInicioUtc(),
                        evento.getDataTerminoUtc(),
                        urlLogo(evento),
                        evento.getCriadoEm(),
                        null,
                        null))
                .toList();
        return new PaginaEventosResposta(itens, pagina.pagina(), pagina.tamanho(),
                pagina.totalItens(), pagina.totalPaginas());
    }

    public PaginaEventosResposta paraPaginaMeusEventosResposta(PaginaMeusEventos pagina) {
        List<EventoResumoResposta> itens = pagina.itens().stream()
                .map(item -> {
                    Evento evento = item.evento();
                    return new EventoResumoResposta(
                            evento.getId(),
                            evento.getNome(),
                            evento.getTitulo(),
                            evento.getTipo().name(),
                            formato(evento),
                            evento.getStatus().name(),
                            evento.getDataInicioUtc(),
                            evento.getDataTerminoUtc(),
                            urlLogo(evento),
                            evento.getCriadoEm(),
                            null,
                            item.papel().name());
                })
                .toList();
        return new PaginaEventosResposta(itens, pagina.pagina(), pagina.tamanho(),
                pagina.totalItens(), pagina.totalPaginas());
    }

    public PeriodoInscricaoResposta paraPeriodoResposta(Evento evento) {
        PeriodoInscricao periodo = evento.periodoInscricao();
        return new PeriodoInscricaoResposta(
                periodo.inicio(),
                periodo.termino(),
                periodo.prorrogacao(),
                periodo.encerramentoEfetivo());
    }

    public String urlLogo(Evento evento) {
        return evento.getLogoCaminho() == null ? null : "/api/v1/eventos/%s/logo".formatted(evento.getId());
    }

    private String formato(Evento evento) {
        return evento.getFormato() == null ? null : evento.getFormato().name();
    }
}
