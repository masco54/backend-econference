package com.econference.application;

import com.econference.EConferenceApplication;
import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = EConferenceApplication.class)
@ActiveProfiles("test")
class ExecutorBootstrapAdminIT {

    @Autowired
    private PortaRepositorioUsuario userRepositoryPort;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void deveCriarUsuarioAdminVerificadoParaLoginLocal() {
        Usuario admin = userRepositoryPort.findByEmail("admin@econference.local")
                .orElseThrow(() -> new AssertionError("Usuário admin de bootstrap não foi criado"));

        assertThat(admin.isEmailVerificado()).isTrue();
        assertThat(admin.getPapeis()).contains(PapelUsuario.ADMINISTRADOR, PapelUsuario.PARTICIPANTE);
        assertThat(passwordEncoder.matches("Admin@123", admin.getHashSenha())).isTrue();
    }
}
