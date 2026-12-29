package com.econference.evento.dominio;

import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;
import java.util.regex.Pattern;

/** Design do site do evento: cores, banner com ponto focal e seções exibidas (SPEC-DAD-12, SPEC-RN-35). */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignSite {

    static final int FOCO_PADRAO = 50;
    static final String TEMPLATE_MODERNO = "MODERNO";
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

    @Column(name = "design_template", nullable = false, length = 20)
    private String template;

    /** Design inicial de todo evento novo: template moderno com as cinco seções ativas. */
    public static DesignSite padrao() {
        DesignSite design = new DesignSite();
        design.corPrimaria = "#1D4ED8";
        design.corSecundaria = "#0F766E";
        design.corTexto = "#1F2937";
        design.corFundo = "#FFFFFF";
        design.bannerFocoX = FOCO_PADRAO;
        design.bannerFocoY = FOCO_PADRAO;
        design.mostrarSobre = true;
        design.mostrarBotaoInscricao = true;
        design.mostrarNoticias = true;
        design.mostrarPaginas = true;
        design.template = TEMPLATE_MODERNO;
        return design;
    }

    /** Valida e monta um design informado pelo organizador (SPEC-RN-35, SPEC-RN-36). */
    public static DesignSite de(String corPrimaria, String corSecundaria, String corTexto, String corFundo,
                                UUID bannerImagemId, Integer bannerFocoX, Integer bannerFocoY,
                                boolean mostrarSobre, boolean mostrarBotaoInscricao,
                                boolean mostrarNoticias, boolean mostrarPaginas, String template) {
        DesignSite design = new DesignSite();
        design.corPrimaria = validarCor(corPrimaria);
        design.corSecundaria = validarCor(corSecundaria);
        design.corTexto = validarCor(corTexto);
        design.corFundo = validarCor(corFundo);
        design.bannerImagemId = bannerImagemId;
        design.bannerFocoX = validarFoco(bannerFocoX);
        design.bannerFocoY = validarFoco(bannerFocoY);
        design.mostrarSobre = mostrarSobre;
        design.mostrarBotaoInscricao = mostrarBotaoInscricao;
        design.mostrarNoticias = mostrarNoticias;
        design.mostrarPaginas = mostrarPaginas;
        design.template = validarTemplate(template);
        return design;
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
