package com.econference.evento.aplicacao.servico;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

@Component
public class SanitizadorConteudoSite {

    private static final Pattern URL_IMAGEM_PADRAO =
            Pattern.compile("^/api/v1/imagens/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    /**
     * Reduz o HTML ao subconjunto permitido pelo site (SPEC-DEC-09).
     *
     * @param html conteúdo enviado pelo organizador
     * @param imagemDoEvento confirma que o {@code src} de imagem pertence ao próprio evento
     * @return HTML sanitizado; vazio quando a entrada é nula
     */
    public String sanitizar(String html, Predicate<String> imagemDoEvento) {
        if (html == null) {
            return "";
        }
        return politica(imagemDoEvento).sanitize(html);
    }

    private PolicyFactory politica(Predicate<String> imagemDoEvento) {
        return new HtmlPolicyBuilder()
                .allowElements("h2", "h3", "h4", "p", "br", "strong", "b", "em", "i", "ul", "ol", "li")
                .allowElements("a")
                .allowAttributes("href").onElements("a")
                .allowUrlProtocols("http", "https", "mailto")
                .allowElements((elemento, atributos) -> temSrc(atributos) ? "img" : null, "img")
                .allowAttributes("src").matching((elemento, atributo, valor) ->
                        URL_IMAGEM_PADRAO.matcher(valor).matches() && imagemDoEvento.test(valor) ? valor : null)
                .onElements("img")
                .allowAttributes("alt").onElements("img")
                .requireRelsOnLinks("noopener", "noreferrer", "nofollow")
                .toFactory();
    }

    private static boolean temSrc(List<String> atributos) {
        for (int i = 0; i + 1 < atributos.size(); i += 2) {
            if ("src".equalsIgnoreCase(atributos.get(i))) {
                return true;
            }
        }
        return false;
    }
}
