package br.edu.mackenzie.auditoriointeligente.certificate.entities;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Certificado de participação.
 *
 * <ul>
 *   <li>{@link TipoCertificado#SESSAO}: um por inscrição com presença registrada.</li>
 *   <li>{@link TipoCertificado#EVENTO}: um por pessoa e evento, para quem teve presença em todas
 *       as sessões do evento. A carga horária é a soma das sessões.</li>
 * </ul>
 *
 * <p>Os dados impressos (nome, títulos, datas, carga horária) são copiados no momento da emissão:
 * se a sessão ou o evento forem editados depois, o certificado já emitido não muda. O PDF não é
 * guardado; ele é gerado a partir destes dados a cada download.
 */
@Entity
@Table(name = "certificado")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Certificado {

// Attributes

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoCertificado tipo;

    /** Código de verificação impresso no PDF. */
    @Column(nullable = false, length = 20, updatable = false)
    private String codigo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    /** Nulo no certificado de evento. */
    @ManyToOne
    @JoinColumn(name = "sessao_id")
    private Sessao sessao;

    /** Nulo no certificado de evento. */
    @ManyToOne
    @JoinColumn(name = "inscricao_id")
    private Inscricao inscricao;

    @Column(name = "nome_participante", nullable = false, length = 150)
    private String nomeParticipante;

    @Column(name = "email_participante", nullable = false, length = 254)
    private String emailParticipante;

    @Column(name = "titulo_evento", nullable = false, length = 200)
    private String tituloEvento;

    @Column(name = "titulo_sessao", length = 200)
    private String tituloSessao;

    /** Nome do TipoSessao no momento da emissão (ex.: "PALESTRA"). Nulo no certificado de evento. */
    @Column(name = "tipo_sessao", length = 40)
    private String tipoSessao;

    @Column(name = "nome_palestrante", length = 200)
    private String nomePalestrante;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Column(name = "carga_horaria_minutos", nullable = false)
    private Integer cargaHorariaMinutos;

    @Column(name = "emitido_em", nullable = false)
    private Instant emitidoEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;

    @ManyToOne
    @JoinColumn(name = "revogado_por_id")
    private Usuario revogadoPor;

    @Column(name = "motivo_revogacao", columnDefinition = "text")
    private String motivoRevogacao;

// Factories

    /** Certificado de uma sessão, para uma inscrição com presença registrada. */
    public static Certificado daSessao(Inscricao inscricao, String codigo, Instant agora) {
        if (inscricao.getUsuario() == null || !inscricao.temPresenca()) {
            throw new IllegalStateException("Só há certificado para inscrição com presença registrada.");
        }
        Sessao sessao = inscricao.getSessao();
        Certificado certificado = base(TipoCertificado.SESSAO, inscricao.getUsuario(), sessao.getEvento(), codigo, agora);
        certificado.sessao = sessao;
        certificado.inscricao = inscricao;
        certificado.tituloSessao = sessao.getTitulo();
        certificado.tipoSessao = sessao.getTipo().name();
        certificado.nomePalestrante = sessao.getNomePalestrante();
        certificado.dataInicio = sessao.getDataInicio();
        certificado.dataFim = sessao.getDataFim();
        certificado.cargaHorariaMinutos = duracaoEmMinutos(sessao);
        return certificado;
    }

    /** Certificado do evento inteiro: a pessoa esteve presente em todas as sessões informadas. */
    public static Certificado doEvento(Usuario usuario, Evento evento, List<Sessao> sessoes, String codigo, Instant agora) {
        if (sessoes.isEmpty()) {
            throw new IllegalStateException("O evento não tem sessões.");
        }
        Certificado certificado = base(TipoCertificado.EVENTO, usuario, evento, codigo, agora);
        certificado.dataInicio = sessoes.stream().map(Sessao::getDataInicio).min(Comparator.naturalOrder()).orElseThrow();
        certificado.dataFim = sessoes.stream().map(Sessao::getDataFim).max(Comparator.naturalOrder()).orElseThrow();
        certificado.cargaHorariaMinutos = sessoes.stream().mapToInt(Certificado::duracaoEmMinutos).sum();
        return certificado;
    }

    private static Certificado base(TipoCertificado tipo, Usuario usuario, Evento evento, String codigo, Instant agora) {
        Certificado certificado = new Certificado();
        certificado.tipo = tipo;
        certificado.codigo = codigo;
        certificado.usuario = usuario;
        certificado.evento = evento;
        certificado.nomeParticipante = usuario.getNome();
        certificado.emailParticipante = usuario.getEmail();
        certificado.tituloEvento = evento.getTitulo();
        certificado.emitidoEm = agora;
        return certificado;
    }

    private static int duracaoEmMinutos(Sessao sessao) {
        return (int) Duration.between(sessao.getPeriodoInicio(), sessao.getPeriodoFim()).toMinutes();
    }

// Methods

    public void revogar(Usuario responsavel, String motivo, Instant agora) {
        if (isRevogado()) {
            throw new IllegalStateException("Este certificado já foi revogado.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Informe o motivo da revogação.");
        }
        this.revogadoEm = agora;
        this.revogadoPor = responsavel;
        this.motivoRevogacao = motivo.trim();
    }

    public boolean isRevogado() {
        return revogadoEm != null;
    }

    public boolean pertenceA(Long usuarioId) {
        return usuario.getId() != null && usuario.getId().equals(usuarioId);
    }
}
