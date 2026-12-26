package com.econference.evento.dominio;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public record ChecklistPublicacao(List<Item> itens) {

    private static final ZoneId FUSO_EVENTO = ZoneId.of("America/Sao_Paulo");

    public record Item(String codigo, boolean concluido, String mensagem) {
    }

    public static ChecklistPublicacao calcular(Evento evento, boolean nomeOrganizadorCompleto,
                                               boolean emailVerificado, boolean possuiModalidadeAtiva,
                                               Instant agora) {
        boolean presencialOuHibrido = evento.getFormato() == FormatoEvento.PRESENCIAL
                || evento.getFormato() == FormatoEvento.HIBRIDO;

        List<Item> itens = new ArrayList<>();
        itens.add(item("LOGO", evento.getLogoCaminho() != null, "Envie o logo do evento"));
        itens.add(item("NOME", preenchido(evento.getNome()), "Informe o nome do evento"));
        itens.add(item("TITULO", preenchido(evento.getTitulo()), "Informe o título do evento"));
        itens.add(item("TEMA", preenchido(evento.getTema()), "Informe o tema do evento"));
        itens.add(item("DATA_INICIO", dataInicioValida(evento.getDataInicioUtc(), agora),
                "A data de início deve ser hoje ou posterior"));
        itens.add(item("DATA_TERMINO", dataTerminoValida(evento.getDataInicioUtc(), evento.getDataTerminoUtc(), agora),
                "A data de término deve estar no futuro e após o início"));
        if (presencialOuHibrido) {
            itens.add(item("LOCAL", preenchido(evento.getLocalNome()) && preenchido(evento.getLocalEndereco()),
                    "Informe o nome e o endereço do local"));
        }
        itens.add(item("FORMATO", evento.getFormato() != null, "Escolha o formato do evento"));
        itens.add(item("MODALIDADE_ATIVA", possuiModalidadeAtiva, "Cadastre ao menos uma modalidade ativa"));
        itens.add(item("NOME_ORGANIZADOR", nomeOrganizadorCompleto,
                "Informe nome e sobrenome do organizador"));
        itens.add(item("EMAIL_VERIFICADO", emailVerificado, "Verifique o e-mail do organizador"));
        return new ChecklistPublicacao(List.copyOf(itens));
    }

    public boolean completo() {
        return itens.stream().allMatch(Item::concluido);
    }

    public List<Item> pendentes() {
        return itens.stream().filter(item -> !item.concluido()).toList();
    }

    private static Item item(String codigo, boolean concluido, String mensagemPendente) {
        return new Item(codigo, concluido, concluido ? "Concluído" : mensagemPendente);
    }

    private static boolean dataInicioValida(Instant inicio, Instant agora) {
        if (inicio == null) {
            return false;
        }
        LocalDate hoje = agora.atZone(FUSO_EVENTO).toLocalDate();
        return !inicio.atZone(FUSO_EVENTO).toLocalDate().isBefore(hoje);
    }

    private static boolean dataTerminoValida(Instant inicio, Instant termino, Instant agora) {
        return termino != null && termino.isAfter(agora) && inicio != null && termino.isAfter(inicio);
    }

    private static boolean preenchido(String valor) {
        return valor != null && !valor.isBlank();
    }
}
