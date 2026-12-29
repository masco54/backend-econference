package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Endereço público do site do evento (SPEC-RN-15 a 17). */
public final class EnderecoSite {

    public static final String MOTIVO_FORMATO_INVALIDO = "FORMATO_INVALIDO";
    public static final String MOTIVO_RESERVADO = "RESERVADO";
    public static final String MOTIVO_EM_USO = "EM_USO";

    private static final int TAMANHO_MINIMO = 3;
    private static final int TAMANHO_MAXIMO = 60;
    private static final Pattern FORMATO = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private static final Set<String> RESERVADOS = Set.of(
            "login", "register", "verify-email", "forgot-password", "reset-password", "events", "organizer",
            "admin", "participant", "reviewer", "activate", "event-request", "organizer-activation", "about",
            "contact", "news", "api", "convite", "inscricao", "privacidade", "assets");

    private EnderecoSite() {
    }

    /** Remove espaços das pontas e converte para minúsculas; {@code null} continua {@code null}. */
    public static String normalizar(String bruto) {
        return bruto == null ? null : bruto.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean formatoValido(String endereco) {
        return endereco.length() >= TAMANHO_MINIMO && endereco.length() <= TAMANHO_MAXIMO
                && FORMATO.matcher(endereco).matches();
    }

    public static boolean reservado(String endereco) {
        return RESERVADOS.contains(endereco);
    }

    /** Endereço já normalizado: exige formato válido (400) e não reservado (409). */
    public static void exigirUtilizavel(String endereco) {
        if (!formatoValido(endereco)) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "Endereço do site inválido",
                    Map.of("enderecoSite", "Use de 3 a 60 caracteres: letras minúsculas, números e hífen, "
                            + "sem hífen nas pontas nem repetido"));
        }
        if (reservado(endereco)) {
            throw new ConflitoNegocioExcecao("ENDERECO_RESERVADO", "Endereço reservado pelo sistema");
        }
    }

    /** Base sugerida a partir do nome: sem acentos, minúsculas, hifenizada; completa com {@code -evento} se curta. */
    public static String sugerirBase(String nome) {
        String semAcento = Normalizer.normalize(nome == null ? "" : nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String base = truncar(semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", ""), TAMANHO_MAXIMO);
        if (base.isEmpty()) {
            return "evento";
        }
        if (base.length() < TAMANHO_MINIMO) {
            return truncar(base + "-evento", TAMANHO_MAXIMO);
        }
        return base;
    }

    /** Acrescenta {@code -n} à base respeitando o limite de 60 caracteres. */
    public static String comSufixo(String base, int numero) {
        String sufixo = "-" + numero;
        return truncar(base, TAMANHO_MAXIMO - sufixo.length()) + sufixo;
    }

    private static String truncar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo).replaceAll("-+$", "");
    }

    /** Motivo de indisponibilidade de um endereço normalizado, ou {@code null} se formato e reservados passam. */
    public static String motivoRecusa(String endereco) {
        if (!formatoValido(endereco)) {
            return MOTIVO_FORMATO_INVALIDO;
        }
        return reservado(endereco) ? MOTIVO_RESERVADO : null;
    }
}
