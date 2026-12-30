package com.econference.evento.dominio;

import com.econference.utilitario.dominio.EntidadeBase;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.ErroRequisicaoExcecao;
import com.econference.utilitario.excecao.NegocioExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "eventos", schema = "evento")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Evento extends EntidadeBase {

    @Column(name = "organizador_id", nullable = false, updatable = false)
    private UUID organizadorId;

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    @Column(name = "titulo", length = 200)
    private String titulo;

    @Column(name = "sigla", length = 20)
    private String sigla;

    @Column(name = "tema", length = 500)
    private String tema;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 40)
    private TipoEvento tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "formato", length = 20)
    private FormatoEvento formato;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusEvento status;

    @Column(name = "logo_caminho", length = 500)
    private String logoCaminho;

    @Column(name = "data_inicio_utc")
    private Instant dataInicioUtc;

    @Column(name = "data_termino_utc")
    private Instant dataTerminoUtc;

    @Column(name = "local_nome", length = 200)
    private String localNome;

    @Column(name = "local_endereco", length = 300)
    private String localEndereco;

    @Column(name = "publicado_em")
    private Instant publicadoEm;

    @Column(name = "encerrado_em")
    private Instant encerradoEm;

    @Column(name = "inscricao_inicio_utc")
    private Instant inscricaoInicioUtc;

    @Column(name = "inscricao_termino_utc")
    private Instant inscricaoTerminoUtc;

    @Column(name = "inscricao_prorrogacao_utc")
    private Instant inscricaoProrrogacaoUtc;

    @Column(name = "endereco_site", length = 60)
    private String enderecoSite;

    @Embedded
    private DesignSite design;

    @Embedded
    private ConteudoSite conteudo;

    public static Evento novoRascunho(UUID organizadorId, String nome, TipoEvento tipo, FormatoEvento formato) {
        Evento evento = new Evento();
        evento.organizadorId = organizadorId;
        evento.nome = nome;
        evento.titulo = nome;
        evento.tipo = tipo;
        evento.formato = formato;
        evento.status = StatusEvento.RASCUNHO;
        evento.design = DesignSite.padrao();
        return evento;
    }

    public void verificarEditavel() {
        if (status == StatusEvento.PUBLICADO) {
            throw new ConflitoNegocioExcecao("EVENTO_PUBLICADO_IMUTAVEL",
                    "Evento publicado não pode ter a configuração básica alterada");
        }
        verificarNaoEncerrado();
    }

    public void verificarModalidadeCriavel(boolean ativa) {
        verificarNaoEncerrado();
        if (isPublicado() && !ativa) {
            throw new ConflitoNegocioExcecao("EVENTO_PUBLICADO_IMUTAVEL",
                    "Em evento publicado, a modalidade só pode ser criada ativa");
        }
    }

    public void verificarModalidadeAlteravel() {
        verificarNaoEncerrado();
    }

    public void verificarPublicavel() {
        verificarNaoEncerrado();
        if (status != StatusEvento.RASCUNHO) {
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "Somente evento em rascunho pode ser publicado");
        }
    }

    public void verificarEncerravel() {
        verificarNaoEncerrado();
        if (status != StatusEvento.PUBLICADO) {
            throw new ConflitoNegocioExcecao("TRANSICAO_INVALIDA",
                    "Somente evento publicado pode ser encerrado");
        }
    }

    public boolean isPublicado() {
        return status == StatusEvento.PUBLICADO;
    }

    private void verificarNaoEncerrado() {
        if (status == StatusEvento.ENCERRADO) {
            throw new ConflitoNegocioExcecao("EVENTO_ENCERRADO", "Evento encerrado é somente leitura");
        }
    }

    /** Design do site pode mudar em rascunho e publicado, mas não após o encerramento (SPEC-RN-35). */
    public void definirDesign(DesignSite novoDesign) {
        verificarNaoEncerrado();
        this.design = novoDesign;
    }

    /** Conteúdo e contato do site seguem a mesma regra do design: editáveis até o encerramento. */
    public void definirConteudo(ConteudoSite novoConteudo) {
        verificarNaoEncerrado();
        this.conteudo = novoConteudo;
    }

    /** Conteúdo gravado, ou vazio quando o evento ainda não tem nenhum. */
    public ConteudoSite conteudoOuVazio() {
        return conteudo == null ? ConteudoSite.vazio() : conteudo;
    }

    public void definirLogo(String nomeArquivo) {
        verificarEditavel();
        this.logoCaminho = nomeArquivo;
    }

    /**
     * Substitui o período de inscrição inteiro (SPEC-API-09, SPEC-RN-10 a 13, 31 a 33).
     * Em evento publicado só é aceito uma vez, quando ainda não há período gravado (SPEC-DEC-16).
     */
    /**
     * Rascunho aceita trocar ou limpar o endereço. Publicado aceita uma única vez, quando ainda não tem endereço;
     * a reserva na tabela de endereços publicados é feita pelo serviço, na mesma transação.
     */
    public void definirEndereco(String enderecoInformado) {
        verificarNaoEncerrado();
        if (isPublicado() && (enderecoSite != null || enderecoInformado == null)) {
            throw new ConflitoNegocioExcecao("EVENTO_PUBLICADO_IMUTAVEL",
                    "Evento publicado não pode ter o endereço do site alterado");
        }
        String endereco = EnderecoSite.normalizar(enderecoInformado);
        if (endereco != null) {
            EnderecoSite.exigirUtilizavel(endereco);
        }
        this.enderecoSite = endereco;
    }

    public void substituirPeriodoInscricao(PeriodoInscricao periodo, Instant agora) {
        verificarNaoEncerrado();
        if (isPublicado() && inscricaoInicioUtc != null) {
            throw new ConflitoNegocioExcecao("EVENTO_PUBLICADO_IMUTAVEL",
                    "Evento publicado com período de inscrição não pode ter o período alterado");
        }

        Map<String, String> erros = new LinkedHashMap<>();
        if (isPublicado() && (periodo.inicio() == null || periodo.termino() == null)) {
            erros.put("inicio", "Início e término são obrigatórios em evento publicado");
            erros.put("termino", "Início e término são obrigatórios em evento publicado");
        }
        if (periodo.termino() != null && periodo.inicio() == null) {
            erros.put("termino", "Término exige início");
        }
        if (periodo.prorrogacao() != null && periodo.termino() == null) {
            erros.put("prorrogacao", "Prorrogação exige término");
        }
        if (!erros.isEmpty()) {
            throw new ErroRequisicaoExcecao("PERIODO_INVALIDO", "Período de inscrição inválido", erros);
        }

        boolean informaAlgumCampo = periodo.inicio() != null || periodo.termino() != null
                || periodo.prorrogacao() != null;
        if (informaAlgumCampo && dataInicioUtc == null) {
            throw new ConflitoNegocioExcecao("EVENTO_SEM_DATA_INICIO",
                    "Defina a data de início do evento antes de configurar o período de inscrição");
        }

        if (periodo.inicio() != null && periodo.termino() != null
                && !periodo.termino().isAfter(periodo.inicio())) {
            erros.put("termino", "Término deve ser posterior ao início da inscrição");
        }
        if (periodo.termino() != null && periodo.prorrogacao() != null
                && !periodo.prorrogacao().isAfter(periodo.termino())) {
            erros.put("prorrogacao", "Prorrogação deve ser posterior ao término da inscrição");
        }
        if (dataInicioUtc != null) {
            if (periodo.termino() != null && periodo.termino().isAfter(dataInicioUtc)) {
                erros.put("termino", "Término não pode ser posterior ao início do evento");
            }
            if (periodo.prorrogacao() != null && periodo.prorrogacao().isAfter(dataInicioUtc)) {
                erros.put("prorrogacao", "Prorrogação não pode ser posterior ao início do evento");
            }
        }
        if (!erros.isEmpty()) {
            throw new ErroRequisicaoExcecao("PERIODO_INVALIDO", "Período de inscrição inválido", erros);
        }

        if (periodo.prorrogacao() != null && !periodo.prorrogacao().isAfter(agora)) {
            throw new ErroRequisicaoExcecao("PRORROGACAO_NO_PASSADO",
                    "A prorrogação deve ser uma data futura", null);
        }

        this.inscricaoInicioUtc = periodo.inicio();
        this.inscricaoTerminoUtc = periodo.termino();
        this.inscricaoProrrogacaoUtc = periodo.prorrogacao();
    }

    /**
     * Inclui ou adia a prorrogação (SPEC-API-10, SPEC-RN-11, 32, 33). Vale em rascunho e publicado;
     * em publicado não pode ser antecipada (SPEC-ERR-07).
     */
    public void definirProrrogacao(Instant prorrogacao, Instant agora) {
        verificarNaoEncerrado();
        Map<String, String> erros = new LinkedHashMap<>();
        if (prorrogacao == null) {
            erros.put("prorrogacao", "Prorrogação é obrigatória");
        }
        if (inscricaoTerminoUtc == null) {
            erros.put("termino", "Prorrogação exige término do período gravado");
        }
        if (!erros.isEmpty()) {
            throw new ErroRequisicaoExcecao("PERIODO_INVALIDO", "Período de inscrição inválido", erros);
        }
        if (dataInicioUtc == null) {
            throw new ConflitoNegocioExcecao("EVENTO_SEM_DATA_INICIO",
                    "Defina a data de início do evento antes de configurar o período de inscrição");
        }
        if (!prorrogacao.isAfter(inscricaoTerminoUtc)) {
            erros.put("prorrogacao", "Prorrogação deve ser posterior ao término da inscrição");
        }
        if (prorrogacao.isAfter(dataInicioUtc)) {
            erros.put("prorrogacao", "Prorrogação não pode ser posterior ao início do evento");
        }
        if (!erros.isEmpty()) {
            throw new ErroRequisicaoExcecao("PERIODO_INVALIDO", "Período de inscrição inválido", erros);
        }
        if (!prorrogacao.isAfter(agora)) {
            throw new ErroRequisicaoExcecao("PRORROGACAO_NO_PASSADO",
                    "A prorrogação deve ser uma data futura", null);
        }
        if (isPublicado() && inscricaoProrrogacaoUtc != null && prorrogacao.isBefore(inscricaoProrrogacaoUtc)) {
            throw new ConflitoNegocioExcecao("PRORROGACAO_ANTECIPADA",
                    "Em evento publicado a prorrogação não pode ser antecipada");
        }
        this.inscricaoProrrogacaoUtc = prorrogacao;
    }

    public PeriodoInscricao periodoInscricao() {
        return new PeriodoInscricao(inscricaoInicioUtc, inscricaoTerminoUtc, inscricaoProrrogacaoUtc);
    }

    public void substituirConfiguracaoBasica(ConfiguracaoBasicaEvento configuracao) {
        verificarEditavel();
        if (configuracao.dataInicioUtc() != null && configuracao.dataTerminoUtc() != null
                && !configuracao.dataTerminoUtc().isAfter(configuracao.dataInicioUtc())) {
            throw new NegocioExcecao("A data de término deve ser posterior à data de início");
        }
        boolean presencialOuHibrido = configuracao.formato() == FormatoEvento.PRESENCIAL
                || configuracao.formato() == FormatoEvento.HIBRIDO;
        if (presencialOuHibrido && (vazio(configuracao.localNome()) || vazio(configuracao.localEndereco()))) {
            throw new NegocioExcecao("Local (nome e endereço) é obrigatório para eventos presenciais e híbridos");
        }

        this.nome = configuracao.nome();
        this.titulo = configuracao.titulo();
        this.sigla = configuracao.sigla();
        this.tema = configuracao.tema();
        this.tipo = configuracao.tipo();
        this.formato = configuracao.formato();
        this.dataInicioUtc = configuracao.dataInicioUtc();
        this.dataTerminoUtc = configuracao.dataTerminoUtc();
        this.localNome = configuracao.localNome();
        this.localEndereco = configuracao.localEndereco();
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
