package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Design do site do evento: cores, banner com ponto focal e seções exibidas com ordem (SPEC-DAD-12, SPEC-RN-35). */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignSite {

    static final int FOCO_PADRAO = 50;
    static final String TEMPLATE_MODERNO = "MODERNO";
    public static final String CHAVE_SOBRE = "sobre";
    public static final String CHAVE_BOTAO_INSCRICAO = "botaoInscricao";
    public static final String CHAVE_NOTICIAS = "noticias";
    public static final String CHAVE_PAGINAS = "paginas";
    static final Set<String> CHAVES_SECOES = Set.of(
            CHAVE_SOBRE, CHAVE_BOTAO_INSCRICAO, CHAVE_NOTICIAS, CHAVE_PAGINAS);
    public static final List<Secao> SECOES_PADRAO = List.of(
            new Secao(CHAVE_SOBRE, true, 0),
            new Secao(CHAVE_BOTAO_INSCRICAO, true, 1),
            new Secao(CHAVE_NOTICIAS, true, 2),
            new Secao(CHAVE_PAGINAS, true, 3));
    private static final Pattern COR_HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    @Column(name = "design_cor_primaria", nullable = false, length = 7)
    private String corPrimaria;

    @Column(name = "design_cor_secundaria", nullable = false, length = 7)
    private String corSecundaria;

    @Column(name = "design_cor_texto", nullable = false, length = 7)
    private String corTexto;

    @Column(name = "design_cor_fundo", nullable = false, length = 7)
    private String corFundo;

    @Column(name = "design_banner_imagem_id")
    private UUID bannerImagemId;

    @Column(name = "design_banner_foco_x", nullable = false)
    private int bannerFocoX;

    @Column(name = "design_banner_foco_y", nullable = false)
    private int bannerFocoY;

    @Column(name = "design_mostrar_sobre", nullable = false)
    private boolean mostrarSobre;

    @Column(name = "design_mostrar_botao_inscricao", nullable = false)
    private boolean mostrarBotaoInscricao;

    @Column(name = "design_mostrar_noticias", nullable = false)
    private boolean mostrarNoticias;

    @Column(name = "design_mostrar_paginas", nullable = false)
    private boolean mostrarPaginas;

    @Column(name = "design_ordem_sobre", nullable = false)
    private int ordemSobre;

    @Column(name = "design_ordem_botao_inscricao", nullable = false)
    private int ordemBotaoInscricao;

    @Column(name = "design_ordem_noticias", nullable = false)
    private int ordemNoticias;

    @Column(name = "design_ordem_paginas", nullable = false)
    private int ordemPaginas;

    @Column(name = "design_template", nullable = false, length = 20)
    private String template;

    /** Seção ligável do site: chave, se está ativa e a posição de exibição (SPEC-API-50). */
    public record Secao(String chave, boolean ativa, int ordem) {}

    /** Design inicial de todo evento novo: template moderno com as quatro seções ativas na ordem padrão. */
    public static DesignSite padrao() {
        DesignSite design = new DesignSite();
        design.corPrimaria = "#1D4ED8";
        design.corSecundaria = "#0F766E";
        design.corTexto = "#1F2937";
        design.corFundo = "#FFFFFF";
        design.bannerFocoX = FOCO_PADRAO;
        design.bannerFocoY = FOCO_PADRAO;
        design.aplicarSecoes(SECOES_PADRAO);
        design.template = TEMPLATE_MODERNO;
        return design;
    }

    /** Valida e monta um design informado pelo organizador (SPEC-RN-35, SPEC-RN-36). */
    public static DesignSite de(String corPrimaria, String corSecundaria, String corTexto, String corFundo,
                                UUID bannerImagemId, Integer bannerFocoX, Integer bannerFocoY,
                                List<Secao> secoes, String template) {
        DesignSite design = new DesignSite();
        design.corPrimaria = validarCor(corPrimaria);
        design.corSecundaria = validarCor(corSecundaria);
        design.corTexto = validarCor(corTexto);
        design.corFundo = validarCor(corFundo);
        design.bannerImagemId = bannerImagemId;
        design.bannerFocoX = validarFoco(bannerFocoX);
        design.bannerFocoY = validarFoco(bannerFocoY);
        design.aplicarSecoes(validarSecoes(secoes));
        design.template = validarTemplate(template);
        return design;
    }

    /** Seções na ordem de exibição, da primeira à última. */
    public List<Secao> listarSecoes() {
        return Stream.of(
                        new Secao(CHAVE_SOBRE, mostrarSobre, ordemSobre),
                        new Secao(CHAVE_BOTAO_INSCRICAO, mostrarBotaoInscricao, ordemBotaoInscricao),
                        new Secao(CHAVE_NOTICIAS, mostrarNoticias, ordemNoticias),
                        new Secao(CHAVE_PAGINAS, mostrarPaginas, ordemPaginas))
                .sorted(Comparator.comparingInt(Secao::ordem))
                .toList();
    }

    private void aplicarSecoes(List<Secao> secoes) {
        Map<String, Secao> porChave = new HashMap<>();
        secoes.forEach(secao -> porChave.put(secao.chave(), secao));
        Secao sobre = porChave.get(CHAVE_SOBRE);
        Secao botao = porChave.get(CHAVE_BOTAO_INSCRICAO);
        Secao noticias = porChave.get(CHAVE_NOTICIAS);
        Secao paginas = porChave.get(CHAVE_PAGINAS);
        this.mostrarSobre = sobre.ativa();
        this.ordemSobre = sobre.ordem();
        this.mostrarBotaoInscricao = botao.ativa();
        this.ordemBotaoInscricao = botao.ordem();
        this.mostrarNoticias = noticias.ativa();
        this.ordemNoticias = noticias.ordem();
        this.mostrarPaginas = paginas.ativa();
        this.ordemPaginas = paginas.ordem();
    }

    /** Exige as quatro seções, chaves conhecidas sem repetição e ordens distintas e não negativas. */
    private static List<Secao> validarSecoes(List<Secao> secoes) {
        if (secoes == null || secoes.size() != CHAVES_SECOES.size()) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    "O design deve informar cada uma das seções: " + String.join(", ", CHAVES_SECOES), null);
        }
        Set<String> chaves = new HashSet<>();
        Set<Integer> ordens = new HashSet<>();
        for (Secao secao : secoes) {
            if (secao == null || !CHAVES_SECOES.contains(secao.chave()) || !chaves.add(secao.chave())) {
                throw new ErroRequisicaoExcecao("ERRO_VALIDACAO", "Seção de design inválida ou repetida", null);
            }
            if (secao.ordem() < 0 || !ordens.add(secao.ordem())) {
                throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                        "A ordem das seções deve ser um número não negativo e sem repetição", null);
            }
        }
        return secoes;
    }

    private static String validarCor(String cor) {
        if (cor == null || !COR_HEX.matcher(cor).matches()) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    "A cor deve estar no formato hexadecimal #RRGGBB", null);
        }
        return cor.toUpperCase();
    }

    private static int validarFoco(Integer foco) {
        if (foco == null || foco < 0 || foco > 100) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    "O ponto focal do banner deve estar entre 0 e 100", null);
        }
        return foco;
    }

    /** Ausente assume o template padrão; presente e diferente de MODERNO é recusado (SPEC-RN-36). */
    private static String validarTemplate(String template) {
        if (template == null || template.isBlank()) {
            return TEMPLATE_MODERNO;
        }
        if (!TEMPLATE_MODERNO.equalsIgnoreCase(template.trim())) {
            throw new ErroRequisicaoExcecao("ERRO_VALIDACAO",
                    "O template deve ser " + TEMPLATE_MODERNO, null);
        }
        return TEMPLATE_MODERNO;
    }
}
