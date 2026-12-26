package com.econference.evento.adaptador.entrada.web.dto.mapeador;

import com.econference.evento.adaptador.entrada.web.dto.resposta.ChecklistResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.ChecklistResposta.ItemChecklistResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.EventoResumoResposta;
import com.econference.evento.adaptador.entrada.web.dto.resposta.PaginaEventosResposta;
import com.econference.evento.dominio.ChecklistPublicacao;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.PaginaEventos;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MapeadorEvento {

    public EventoResposta paraResposta(Evento evento) {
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
                evento.getAtualizadoEm());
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
                        evento.getCriadoEm()))
                .toList();
        return new PaginaEventosResposta(itens, pagina.pagina(), pagina.tamanho(),
                pagina.totalItens(), pagina.totalPaginas());
    }

    private String urlLogo(Evento evento) {
        return evento.getLogoCaminho() == null ? null : "/api/v1/eventos/%s/logo".formatted(evento.getId());
    }

    private String formato(Evento evento) {
        return evento.getFormato() == null ? null : evento.getFormato().name();
    }
}
