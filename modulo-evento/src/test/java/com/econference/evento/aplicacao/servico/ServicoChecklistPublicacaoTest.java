package com.econference.evento.aplicacao.servico;

import com.econference.evento.aplicacao.porta.saida.PortaRepositorioConviteOrganizador;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioEvento;
import com.econference.evento.aplicacao.porta.saida.PortaRepositorioModalidade;
import com.econference.evento.dominio.Evento;
import com.econference.evento.dominio.FormatoEvento;
import com.econference.evento.dominio.ModalidadeInscricao;
import com.econference.evento.dominio.TipoEvento;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario;
import com.econference.utilitario.contrato.PortaIdentidadeUsuario.IdentidadeUsuario;
import com.econference.utilitario.contrato.PortaUsuarioAtual;
import com.econference.utilitario.contrato.PortaUsuarioAtual.UsuarioAtual;
import com.econference.utilitario.excecao.ConflitoNegocioExcecao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ServicoChecklistPublicacaoTest {

    private static final Instant AGORA = Instant.parse("2026-06-10T12:00:00Z");
    private final UUID organizadorId = UUID.randomUUID();
    private final UUID eventoId = UUID.randomUUID();
    private final PortaRepositorioEvento repositorioEvento = mock(PortaRepositorioEvento.class);
    private final PortaRepositorioModalidade repositorioModalidade = mock(PortaRepositorioModalidade.class);
    private final PortaIdentidadeUsuario identidadeUsuario = mock(PortaIdentidadeUsuario.class);
    private final PortaUsuarioAtual usuarioAtual = mock(PortaUsuarioAtual.class);
    private final PortaRepositorioConviteOrganizador repositorioConvite = mock(PortaRepositorioConviteOrganizador.class);
    private final ServicoChecklistPublicacao servico = new ServicoChecklistPublicacao(
            repositorioEvento, repositorioModalidade, identidadeUsuario,
            new ServicoAcessoEvento(repositorioEvento, repositorioConvite, usuarioAtual),
            Clock.fixed(AGORA, ZoneOffset.UTC));

    @BeforeEach
    void prepararEventoCompleto() {
        Evento evento = spy(Evento.novoRascunho(organizadorId, "Congresso", TipoEvento.CONGRESSO,
                FormatoEvento.ONLINE));
        evento.setTema("Tecnologia");
        evento.setLogoCaminho("logo.png");
        evento.setDataInicioUtc(Instant.parse("2026-06-20T12:00:00Z"));
        evento.setDataTerminoUtc(Instant.parse("2026-06-21T12:00:00Z"));
        doReturn(eventoId).when(evento).getId();
        ModalidadeInscricao modalidade = mock(ModalidadeInscricao.class);
        when(modalidade.isAtiva()).thenReturn(true);
        when(usuarioAtual.obterUsuarioAtual()).thenReturn(new UsuarioAtual(organizadorId, Set.of("ORGANIZADOR")));
        when(repositorioEvento.buscarPorId(eventoId)).thenReturn(Optional.of(evento));
        when(repositorioEvento.buscarPorIdComBloqueio(eventoId)).thenReturn(Optional.of(evento));
        when(repositorioEvento.publicarSeRascunho(eventoId, AGORA)).thenReturn(true);
        when(repositorioModalidade.listarDoEvento(eventoId)).thenReturn(List.of(modalidade));
    }

    @Test
    void organizadorSemNomePodeCompletarChecklistEPublicar() {
        when(identidadeUsuario.findById(organizadorId))
                .thenReturn(Optional.of(new IdentidadeUsuario(organizadorId, null, null, null, true, Set.of())));

        assertThat(servico.consultarChecklist(eventoId).completo()).isTrue();
        servico.publicar(eventoId);

        verify(repositorioEvento).publicarSeRascunho(eventoId, AGORA);
    }

    @Test
    void emailNaoVerificadoContinuaImpedindoPublicacao() {
        when(identidadeUsuario.findById(organizadorId))
                .thenReturn(Optional.of(new IdentidadeUsuario(organizadorId, null, null, null, false, Set.of())));

        assertThat(servico.consultarChecklist(eventoId).pendentes())
                .extracting(item -> item.codigo())
                .containsExactly("EMAIL_VERIFICADO");
        assertThatThrownBy(() -> servico.publicar(eventoId)).isInstanceOf(ConflitoNegocioExcecao.class);
        verify(repositorioEvento, never()).publicarSeRascunho(any(), any());
    }
}
