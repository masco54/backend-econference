package com.econference.autenticacao.configuracao;

import com.econference.autenticacao.seguranca.FiltroAutenticacaoJwt;
import com.econference.utilitario.excecao.RespostaErro;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ConfiguracaoSeguranca {

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    // Os matchers do console H2 só são criados quando o console está habilitado: sem o bean, avaliá-los falha em toda requisição.
    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleHabilitado;

    private final FiltroAutenticacaoJwt jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public ConfiguracaoSeguranca(FiltroAutenticacaoJwt jwtAuthenticationFilter, ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, RequestAttributeSecurityContextRepository securityContextRepository) throws Exception {
        var repositorioCsrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repositorioCsrf.setHeaderName("X-XSRF-TOKEN");

        http
            .csrf(csrf -> {
                csrf.csrfTokenRepository(repositorioCsrf);
                if (h2ConsoleHabilitado) {
                    csrf.ignoringRequestMatchers(PathRequest.toH2Console());
                }
            })
            .cors(cors -> cors.configurationSource(authCorsConfigurationSource()))
            .securityContext(context -> context.securityContextRepository(securityContextRepository))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> escreverErro(
                        response, HttpServletResponse.SC_UNAUTHORIZED,
                        "Autenticação necessária", "NAO_AUTENTICADO"))
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    if (accessDeniedException instanceof CsrfException) {
                        escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                                "Token CSRF ausente ou inválido", "CSRF_INVALIDO");
                    } else {
                        escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                                "Acesso negado", "ACESSO_NEGADO");
                    }
                }))
            .authorizeHttpRequests(auth -> {
                if (h2ConsoleHabilitado) {
                    auth.requestMatchers(PathRequest.toH2Console()).permitAll();
                }
                auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/v1/autenticacao/csrf",
                    "/api/v1/autenticacao/registrar",
                    "/api/v1/autenticacao/verificar-email",
                    "/api/v1/autenticacao/reenviar-verificacao",
                    "/api/v1/autenticacao/entrar",
                    "/api/v1/autenticacao/senha/esquecida",
                    "/api/v1/autenticacao/senha/redefinir",
                    "/api/v1/eventos/criacao-rapida",
                    "/actuator/**",
                    "/api/v1/*/saude"
                ).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/convites/consulta", "/api/v1/convites/ativacao").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/site/*/inscricoes").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/inscricoes/consulta").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/eventos/*/logo").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/imagens/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/site/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/eventos/administracao/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/eventos/*").hasRole("ADMINISTRADOR")
                .anyRequest().authenticated();
            })
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    @Bean
    public static RequestAttributeSecurityContextRepository securityContextRepository() {
        return new RequestAttributeSecurityContextRepository();
    }

    @Bean
    public CorsConfigurationSource authCorsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Retry-After", "Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private void escreverErro(HttpServletResponse response, int status, String mensagem, String codigo)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), new RespostaErro(mensagem, codigo));
    }
}
