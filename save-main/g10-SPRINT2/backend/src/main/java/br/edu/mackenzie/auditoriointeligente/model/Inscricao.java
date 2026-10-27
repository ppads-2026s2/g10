package br.edu.mackenzie.auditoriointeligente.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inscricoes", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"usuario_id", "sessao_id"})
})
public class Inscricao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "sessao_id")
    private Sessaoinscricao sessao;

    @Enumerated(EnumType.STRING)
    private StatusInscricao status;

    private LocalDateTime dataInscricao = LocalDateTime.now();

    public enum StatusInscricao {
        CONFIRMADA, FILA_DE_ESPERA, CANCELADA
    }

    // Getters e Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Sessaoinscricao getSessao() { return sessao; }
    public void setSessao(Sessaoinscricao sessao2) { this.sessao = sessao2; }
    public StatusInscricao getStatus() { return status; }
    public void setStatus(StatusInscricao status) { this.status = status; }
    public LocalDateTime getDataInscricao() { return dataInscricao; }
    public void setDataInscricao(LocalDateTime dataInscricao) { this.dataInscricao = dataInscricao; }
}