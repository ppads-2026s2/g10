package br.edu.mackenzie.auditoriointeligente.registration.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import java.time.Instant;
import java.util.UUID;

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
 * <p>A inscrição pertence a um {@link Usuario}: para participar é preciso ter conta. Os campos
 * nomeExterno/emailExterno só existem por causa de inscrições antigas (Sprint 3), quando o
 * assistente podia registrar na porta alguém sem conta. Essas não podem receber presença.
 *
 * <p>Presença: só em inscrição CONFIRMADA. É registrada pela leitura do QR Code
 * ({@link #getCodigoCheckin()}), pela lista de chamada ou ao registrar um extra na porta.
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

    /** Vai dentro do QR Code que o aluno mostra na porta. Aleatório para não ser adivinhado. */
    @Column(name = "codigo_checkin", nullable = false, updatable = false)
    private UUID codigoCheckin;

    @Column(name = "presente_em")
    private Instant presenteEm;

    @ManyToOne
    @JoinColumn(name = "presenca_registrada_por_id")
    private Usuario presencaRegistradaPor;

    protected Inscricao() {
    }

    private Inscricao(Sessao sessao, Usuario usuario, StatusInscricao status, Instant agora) {
        this.sessao = sessao;
        this.usuario = usuario;
        this.status = status;
        this.criadaEm = agora;
        this.codigoCheckin = UUID.randomUUID();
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

    /**
     * Extra registrado pelo assistente na porta. Só para quem tem conta no sistema: a pessoa está
     * ali, então a presença já é registrada junto.
     */
    public static Inscricao extraDeUsuario(Sessao sessao, Usuario usuario, Usuario assistente, Instant agora) {
        Inscricao inscricao = new Inscricao(sessao, usuario, StatusInscricao.CONFIRMADA, agora);
        inscricao.extra = true;
        inscricao.registradaPor = assistente;
        inscricao.registrarPresenca(assistente, agora);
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

    /** Quem estava na fila chegou na porta e havia vaga: vira extra confirmado (e presente). */
    public void confirmarComoExtra(Usuario assistente, Instant agora) {
        confirmar(agora);
        this.extra = true;
        this.registradaPor = assistente;
        registrarPresenca(assistente, agora);
    }

    public void cancelar(Instant agora) {
        if (status == StatusInscricao.CANCELADA) {
            throw new IllegalStateException("Esta inscrição já está cancelada.");
        }
        this.status = StatusInscricao.CANCELADA;
        this.canceladaEm = agora;
    }

    /**
     * Marca a presença (leitura do QR Code, lista de chamada ou extra na porta). As regras de
     * horário ficam no PresencaService; aqui ficam as que valem sempre.
     */
    public void registrarPresenca(Usuario responsavel, Instant agora) {
        if (usuario == null) {
            throw new IllegalStateException("Só é possível registrar presença de quem tem conta no sistema.");
        }
        if (status != StatusInscricao.CONFIRMADA) {
            throw new IllegalStateException("Só é possível registrar presença em inscrição confirmada.");
        }
        if (temPresenca()) {
            throw new IllegalStateException("A presença desta inscrição já foi registrada.");
        }
        this.presenteEm = agora;
        this.presencaRegistradaPor = responsavel;
    }

    /** Desfaz uma presença marcada por engano (só o organizador; ver PresencaService). */
    public void removerPresenca() {
        if (!temPresenca()) {
            throw new IllegalStateException("Esta inscrição não tem presença registrada.");
        }
        this.presenteEm = null;
        this.presencaRegistradaPor = null;
    }

    public boolean temPresenca() {
        return presenteEm != null;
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

    public UUID getCodigoCheckin() {
        return codigoCheckin;
    }

    public Instant getPresenteEm() {
        return presenteEm;
    }

    public Usuario getPresencaRegistradaPor() {
        return presencaRegistradaPor;
    }
}
