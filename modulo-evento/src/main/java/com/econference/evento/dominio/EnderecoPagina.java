package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Endereço de página do site, único no evento (SPEC-RN-20, SPEC-DEC-15). */
public final class EnderecoPagina {

    public static final String PAGINA_PADRAO = "pagina";

    private static final int TAMANHO_MAXIMO = 60;
    private static final Pattern FORMATO = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    private static final Set<String> RESERVADOS = Set.of("noticias", "inscricao");

    private EnderecoPagina() {
    }

    public static boolean formatoValido(String endereco) {
        return endereco.length() <= TAMANHO_MAXIMO && FORMATO.matcher(endereco).matches();
    }

    public static boolean reservado(String endereco) {
        return RESERVADOS.contains(endereco);
    }

    /** Endereço informado já normalizado: formato inválido (400) ou reservado (409). */
    public static void exigirFormatoValido(String endereco) {
        if (!formatoValido(endereco)) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "Endereço da página inválido",
                    Map.of("endereco", "Use de 1 a 60 caracteres: letras minúsculas, números e hífen, "
                            + "sem hífen nas pontas nem repetido"));
        }
        if (reservado(endereco)) {
            throw new ConflitoNegocioExcecao("ENDERECO_PAGINA_RESERVADO", "Endereço reservado pelo sistema");
        }
    }

    /** Base gerada do título; {@code pagina} se não sobrar caractere válido. */
    public static String sugerirBase(String titulo) {
        String semAcento = Normalizer.normalize(titulo == null ? "" : titulo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String base = semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            return PAGINA_PADRAO;
        }
        return truncar(base, TAMANHO_MAXIMO);
    }

    /** Acrescenta {@code -n} à base respeitando o limite de 60 caracteres. */
    public static String comSufixo(String base, int numero) {
        String sufixo = "-" + numero;
        return truncar(base, TAMANHO_MAXIMO - sufixo.length()) + sufixo;
    }

    private static String truncar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo).replaceAll("-+$", "");
    }
}
