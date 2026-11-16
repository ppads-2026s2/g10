package br.edu.mackenzie.auditoriointeligente.registration.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Vaga reservada (ou pedida) por uma pessoa em uma Sessão.
 *
 * <p>Ciclo de vida:
 * <pre>
 *   inscrever ──► CONFIRMADA ──────────────► CANCELADA
 *        │            ▲  (promoção automática)    ▲
 *        └─► EM_ESPERA ┘ ─────────────────────────┘
 * </pre>
 *
 * <p>Normalmente a inscrição pertence a um {@link Usuario}. A exceção é o "extra" registrado
 * pelo assistente na porta do evento para quem não tem conta: aí guardamos nome e e-mail.
 */
@Entity
@Table(name = "inscricao")
public class Inscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sessao_id", nullable = false)
    private Sessao sessao;

    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "nome_externo", length = 150)
    private String nomeExterno;

    @Column(name = "email_externo", length = 254)
    private String emailExterno;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private StatusInscricao status;

    @Column(nullable = false)
    private boolean extra = false;

    @ManyToOne
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "confirmada_em")
    private Instant confirmadaEm;

    @Column(name = "cancelada_em")
    private Instant canceladaEm;

    protected Inscricao() {
    }

    private Inscricao(Sessao sessao, Usuario usuario, StatusInscricao status, Instant agora) {
        this.sessao = sessao;
        this.usuario = usuario;
        this.status = status;
        this.criadaEm = agora;
        if (status == StatusInscricao.CONFIRMADA) {
            this.confirmadaEm = agora;
        }
    }

    /** Havia vaga: a inscrição já nasce confirmada. */
    public static Inscricao confirmada(Sessao sessao, Usuario usuario, Instant agora) {
        return new Inscricao(sessao, usuario, StatusInscricao.CONFIRMADA, agora);
    }

    /** Sessão lotada: entra no fim da fila de espera. */
    public static Inscricao naFilaDeEspera(Sessao sessao, Usuario usuario, Instant agora) {
        return new Inscricao(sessao, usuario, StatusInscricao.EM_ESPERA, agora);
    }

    /** Extra registrado pelo assistente para alguém que já tem conta no sistema. */
    public static Inscricao extraDeUsuario(Sessao sessao, Usuario usuario, Usuario assistente, Instant agora) {
        Inscricao inscricao = new Inscricao(sessao, usuario, StatusInscricao.CONFIRMADA, agora);
        inscricao.extra = true;
        inscricao.registradaPor = assistente;
        return inscricao;
    }

    /** Extra registrado pelo assistente para alguém sem conta (só nome e e-mail). */
    public static Inscricao extraSemConta(Sessao sessao, String nome, String email, Usuario assistente, Instant agora) {
        Inscricao inscricao = new Inscricao(sessao, null, StatusInscricao.CONFIRMADA, agora);
        inscricao.nomeExterno = nome.trim();
        inscricao.emailExterno = Usuario.normalizarEmail(email);
        inscricao.extra = true;
        inscricao.registradaPor = assistente;
        return inscricao;
    }

    /** Promoção automática da fila (RN05). */
    public void confirmar(Instant agora) {
        if (status != StatusInscricao.EM_ESPERA) {
            throw new IllegalStateException("Só é possível confirmar uma inscrição que está na fila de espera.");
        }
        this.status = StatusInscricao.CONFIRMADA;
        this.confirmadaEm = agora;
    }

    /** Quem estava na fila chegou na porta e havia vaga: vira extra confirmado. */
    public void confirmarComoExtra(Usuario assistente, Instant agora) {
        confirmar(agora);
        this.extra = true;
        this.registradaPor = assistente;
    }

    public void cancelar(Instant agora) {
        if (status == StatusInscricao.CANCELADA) {
            throw new IllegalStateException("Esta inscrição já está cancelada.");
        }
        this.status = StatusInscricao.CANCELADA;
        this.canceladaEm = agora;
    }

    /** Ativa = ocupa vaga ou lugar na fila. Canceladas não contam para nada. */
    public boolean isAtiva() {
        return status != StatusInscricao.CANCELADA;
    }

    public boolean pertenceA(Long usuarioId) {
        return usuario != null && usuario.getId() != null && usuario.getId().equals(usuarioId);
    }

    public String getNomeParticipante() {
        return usuario != null ? usuario.getNome() : nomeExterno;
    }

    public String getEmailParticipante() {
        return usuario != null ? usuario.getEmail() : emailExterno;
    }

    public Long getId() {
        return id;
    }

    public Sessao getSessao() {
        return sessao;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNomeExterno() {
        return nomeExterno;
    }

    public String getEmailExterno() {
        return emailExterno;
    }

    public StatusInscricao getStatus() {
        return status;
    }

    public boolean isExtra() {
        return extra;
    }

    public Usuario getRegistradaPor() {
        return registradaPor;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public Instant getConfirmadaEm() {
        return confirmadaEm;
    }

    public Instant getCanceladaEm() {
        return canceladaEm;
    }
}
