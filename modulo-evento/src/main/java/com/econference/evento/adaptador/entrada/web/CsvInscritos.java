package com.econference.evento.adaptador.entrada.web;

import com.econference.evento.aplicacao.porta.entrada.CasoUsoInscricao.InscritoResumo;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CSV de inscritos (SPEC-DEC-15): UTF-8 com BOM, {@code ;}, CRLF, campos entre aspas e
 * célula que começa com {@code = + - @ TAB CR} recebe {@code '} na frente (SPEC-SEG-08).
 */
final class CsvInscritos {

    private static final String BOM = "\uFEFF";
    private static final String FIM_DE_LINHA = "\r\n";
    private static final String SEPARADOR = ";";
    private static final String INICIOS_PERIGOSOS = "=+-@\t\r";
    private static final DateTimeFormatter DATA_INSCRICAO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));

    private CsvInscritos() {
    }

    static String gerar(List<InscritoResumo> inscritos) {
        StringBuilder csv = new StringBuilder(BOM);
        csv.append(linha(List.of("Nome", "Sobrenome", "E-mail", "Modalidade", "Data da inscrição")));
        for (InscritoResumo resumo : inscritos) {
            var inscricao = resumo.inscricao();
            csv.append(linha(List.of(
                    inscricao.getPrimeiroNome(),
                    inscricao.getSobrenome(),
                    inscricao.getEmail(),
                    resumo.modalidadeNome(),
                    DATA_INSCRICAO.format(inscricao.getCriadoEm()))));
        }
        return csv.toString();
    }

    private static String linha(List<String> celulas) {
        return celulas.stream().map(CsvInscritos::celula).collect(Collectors.joining(SEPARADOR)) + FIM_DE_LINHA;
    }

    private static String celula(String valor) {
        String seguro = valor == null ? "" : neutralizar(valor);
        return "\"" + seguro.replace("\"", "\"\"") + "\"";
    }

    private static String neutralizar(String valor) {
        if (!valor.isEmpty() && INICIOS_PERIGOSOS.indexOf(valor.charAt(0)) >= 0) {
            return "'" + valor;
        }
        return valor;
    }
}
