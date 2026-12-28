package com.econference.autenticacao.configuracao;

import com.econference.autenticacao.aplicacao.porta.saida.PortaRepositorioUsuario;
import com.econference.autenticacao.dominio.PapelUsuario;
import com.econference.autenticacao.dominio.Usuario;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ExecutorBootstrapAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ExecutorBootstrapAdmin.class);

    private final PortaRepositorioUsuario userRepositoryPort;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin.enabled:true}")
    private boolean enabled;

    @Value("${app.bootstrap.admin.email:admin@econference.local}")
    private String email;

    @Value("${app.bootstrap.admin.password:Admin@123}")
    private String password;

    @Value("${app.bootstrap.admin.first-name:Admin}")
    private String firstName;

    @Value("${app.bootstrap.admin.last-name:Econference}")
    private String lastName;

    @Value("${app.bootstrap.admin.phone:}")
    private String phone;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.debug("Bootstrap do administrador desabilitado por configuração");
            return;
        }

        validateConfiguration();

        userRepositoryPort.findByEmail(email.trim())
                .ifPresentOrElse(this::promoteExistingUser, this::createBootstrapAdmin);
    }

    private void validateConfiguration() {
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("app.bootstrap.admin.email deve ser configurado quando o bootstrap do administrador está habilitado");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("app.bootstrap.admin.password deve ser configurado quando o bootstrap do administrador está habilitado");
        }
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalStateException("app.bootstrap.admin.first-name deve ser configurado quando o bootstrap do administrador está habilitado");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalStateException("app.bootstrap.admin.last-name deve ser configurado quando o bootstrap do administrador está habilitado");
        }
    }

    private void createBootstrapAdmin() {
        Set<PapelUsuario> roles = new HashSet<>();
        roles.add(PapelUsuario.ADMINISTRADOR);
        roles.add(PapelUsuario.PARTICIPANTE);

        Usuario user = Usuario.builder()
                .primeiroNome(firstName.trim())
                .sobrenome(lastName.trim())
                .email(email.trim())
                .telefone(normalizePhone(phone))
                .hashSenha(passwordEncoder.encode(password))
                .emailVerificado(true)
                .papeis(roles)
                .build();

        userRepositoryPort.save(user);
        log.info("Usuário administrador de bootstrap criado para email={}", email.trim());
    }

    private void promoteExistingUser(Usuario user) {
        boolean changed = false;

        if (!user.isEmailVerificado()) {
            user.setEmailVerificado(true);
            changed = true;
        }

        if (user.getPapeis() == null) {
            user.setPapeis(new HashSet<>());
            changed = true;
        }

        if (user.getPapeis().add(PapelUsuario.ADMINISTRADOR)) {
            changed = true;
        }

        if (user.getPapeis().add(PapelUsuario.PARTICIPANTE)) {
            changed = true;
        }

        if (changed) {
            userRepositoryPort.save(user);
            log.info("Usuário existente promovido a administrador de bootstrap email={}", user.getEmail());
            return;
        }

        log.info("Usuário administrador de bootstrap já disponível email={}", user.getEmail());
    }

    private String normalizePhone(String rawPhone) {
        if (rawPhone == null) {
            return null;
        }

        String trimmed = rawPhone.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
