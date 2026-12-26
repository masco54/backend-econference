package com.econference.evento.dominio;

import com.econference.utilitario.dominio.EntidadeBase;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import com.econference.utilitario.excecao.NegocioExcecao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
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

    public static Evento novoRascunho(UUID organizadorId, String nome, TipoEvento tipo, FormatoEvento formato) {
        Evento evento = new Evento();
        evento.organizadorId = organizadorId;
        evento.nome = nome;
        evento.titulo = nome;
        evento.tipo = tipo;
        evento.formato = formato;
        evento.status = StatusEvento.RASCUNHO;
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

    public void definirLogo(String nomeArquivo) {
        verificarEditavel();
        this.logoCaminho = nomeArquivo;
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
