package com.econference.autenticacao.dominio;

import com.econference.utilitario.dominio.EntidadeBase;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "usuarios", schema = "autenticacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario extends EntidadeBase {

    @Column(name = "primeiro_nome", nullable = true, length = 50)
    private String primeiroNome;

    @Column(name = "sobrenome", nullable = true, length = 50)
    private String sobrenome;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "hash_senha", nullable = false, length = 255)
    private String hashSenha;

    @Column(name = "email_verificado", nullable = false)
    @Builder.Default
    private boolean emailVerificado = false;

    @ElementCollection(targetClass = PapelUsuario.class, fetch = FetchType.EAGER)
    @CollectionTable(name = "papeis_usuario", schema = "autenticacao", joinColumns = @JoinColumn(name = "usuario_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "papel")
    @Builder.Default
    private Set<PapelUsuario> papeis = new HashSet<>();
}
