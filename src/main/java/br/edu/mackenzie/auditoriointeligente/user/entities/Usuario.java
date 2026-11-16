package br.edu.mackenzie.auditoriointeligente.user.entities;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    /** Sempre guardado em minúsculas (a unicidade no banco também ignora maiúsculas). */
    @Column(nullable = false, length = 254)
    private String email;

    /** Hash BCrypt. Nulo para quem só entra com a conta Microsoft. */
    @Column(name = "senha_hash", length = 100)
    private String senhaHash;

    /** Identificador da conta Microsoft (claim "oid"). Nulo para quem só usa senha. */
    @Column(name = "microsoft_id", length = 100)
    private String microsoftId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private PapelUsuario papel = PapelUsuario.PARTICIPANTE;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Usuario() {
    }

    public Usuario(String nome, String email, PapelUsuario papel) {
        this.nome = nome;
        this.email = normalizarEmail(email);
        this.papel = papel;
        this.criadoEm = Instant.now();
    }

    public static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public String getMicrosoftId() {
        return microsoftId;
    }

    public void setMicrosoftId(String microsoftId) {
        this.microsoftId = microsoftId;
    }

    public PapelUsuario getPapel() {
        return papel;
    }

    public void setPapel(PapelUsuario papel) {
        this.papel = papel;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public boolean temSenha() {
        return senhaHash != null;
    }
}
