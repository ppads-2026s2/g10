package br.edu.mackenzie.auditoriointeligente.notification.entities;

import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Aviso exibido dentro do sistema (o "sininho"). O e-mail correspondente é enviado à parte. */
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String mensagem;

    @Column(nullable = false)
    private boolean lida = false;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    protected Notificacao() {
    }

    public Notificacao(Usuario usuario, String titulo, String mensagem, Instant criadaEm) {
        this.usuario = usuario;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.criadaEm = criadaEm;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public boolean isLida() {
        return lida;
    }

    public void marcarComoLida() {
        this.lida = true;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }
}
