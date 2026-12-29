package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.SitePublico;

import java.util.List;
import java.util.UUID;

/** Prévia do site para organizadores, em qualquer status do evento (SPEC-RF-15, SPEC-API-44 a 48). */
public interface CasoUsoPreviaEvento {

    SitePublico consultar(UUID eventoId);

    PaginaNoticias listarNoticias(UUID eventoId, int pagina, int tamanho);

    Noticia obterNoticia(UUID eventoId, UUID noticiaId);

    Pagina obterPagina(UUID eventoId, String paginaEndereco);

    List<ModalidadeInscricao> listarModalidades(UUID eventoId);
}
