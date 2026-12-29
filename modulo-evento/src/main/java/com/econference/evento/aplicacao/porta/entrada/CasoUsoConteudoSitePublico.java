package com.econference.evento.aplicacao.porta.entrada;

import com.econference.evento.dominio.Noticia;
import com.econference.evento.dominio.Pagina;
import com.econference.evento.dominio.PaginaNoticias;
import com.econference.evento.dominio.ModalidadeInscricao;

import java.util.List;
import java.util.UUID;

public interface CasoUsoConteudoSitePublico {

    PaginaNoticias listarNoticias(String endereco, int pagina, int tamanho);

    Noticia obterNoticia(String endereco, UUID noticiaId);

    Pagina obterPagina(String endereco, String paginaEndereco);

    List<ModalidadeInscricao> listarModalidades(String endereco);
}
