package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;

import java.util.UUID;

public interface CasoUsoConteudoSitePublico {

    PaginaNoticias listarNoticias(String endereco, int pagina, int tamanho);

    Noticia obterNoticia(String endereco, UUID noticiaId);

    Pagina obterPagina(String endereco, String paginaEndereco);
}
