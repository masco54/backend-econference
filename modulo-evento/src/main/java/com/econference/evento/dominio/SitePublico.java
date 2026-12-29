package com.econference.evento.dominio;

import java.util.List;

/** Visão pública do site de um evento: só dados do evento, situação da inscrição e páginas PUBLICADA. */
public record SitePublico(Evento evento, SituacaoInscricaoSite situacaoInscricao, List<Pagina> paginasPublicadas) {}
