package br.edu.mackenzie.auditoriointeligente.event.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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

@Entity
@Table(name = "sessao")
public class Sessao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoSessao tipo = TipoSessao.OUTRO;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Column(name = "hora_fim", nullable = false)
    private LocalTime horaFim;

    @ManyToOne
    @JoinColumn(name = "espaco_id")
    private Espaco espaco;

    @Column(name = "nome_palestrante", length = 200)
    private String nomePalestrante;

    @Column(name = "nome_monitor", length = 200)
    private String nomeMonitor;

    @Column(nullable = false)
    private Integer vagas;

    // Espelha Espaco.participaDeChecagemDeConflito() no momento do salvamento — necessário
    // porque a EXCLUDE constraint do banco (V2__corrige_exclude_espaco_online.sql) não pode
    // consultar a tabela de Espaço para decidir se entra na checagem. Mantido por
    // SessaoService a cada criar()/atualizar(), nunca definido "à mão" pelo controller.
    @Column(name = "participa_de_conflito", nullable = false)
    private boolean participaDeConflito = true;

    protected Sessao() {
    }

    public Sessao(Evento evento, String titulo, TipoSessao tipo,
                  LocalDate dataInicio, LocalTime horaInicio,
                  LocalDate dataFim, LocalTime horaFim,
                  Espaco espaco, Integer vagas) {
        this.evento = evento;
        this.titulo = titulo;
        this.tipo = tipo;
        this.dataInicio = dataInicio;
        this.horaInicio = horaInicio;
        this.dataFim = dataFim;
        this.horaFim = horaFim;
        this.espaco = espaco;
        this.vagas = vagas;
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public TipoSessao getTipo() {
        return tipo;
    }

    public void setTipo(TipoSessao tipo) {
        this.tipo = tipo;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }

    public LocalTime getHoraFim() {
        return horaFim;
    }

    public void setHoraFim(LocalTime horaFim) {
        this.horaFim = horaFim;
    }

    public Espaco getEspaco() {
        return espaco;
    }

    public void setEspaco(Espaco espaco) {
        this.espaco = espaco;
    }

    public String getNomePalestrante() {
        return nomePalestrante;
    }

    public void setNomePalestrante(String nomePalestrante) {
        this.nomePalestrante = nomePalestrante;
    }

    public String getNomeMonitor() {
        return nomeMonitor;
    }

    public void setNomeMonitor(String nomeMonitor) {
        this.nomeMonitor = nomeMonitor;
    }

    public Integer getVagas() {
        return vagas;
    }

    public void setVagas(Integer vagas) {
        this.vagas = vagas;
    }

    public boolean isParticipaDeConflito() {
        return participaDeConflito;
    }

    public void setParticipaDeConflito(boolean participaDeConflito) {
        this.participaDeConflito = participaDeConflito;
    }

    /** Início do período completo da sessão, combinando data + hora. */
    public LocalDateTime getPeriodoInicio() {
        return LocalDateTime.of(dataInicio, horaInicio);
    }

    /** Fim do período completo da sessão, combinando data + hora. */
    public LocalDateTime getPeriodoFim() {
        return LocalDateTime.of(dataFim, horaFim);
    }

    /** Duas sessões conflitam se seus períodos se sobrepõem (comparação de intervalos [início, fim)). */
    public boolean sobrepoeCom(Sessao outra) {
        return this.getPeriodoInicio().isBefore(outra.getPeriodoFim())
                && outra.getPeriodoInicio().isBefore(this.getPeriodoFim());
    }

    /** Já começou (ou já terminou) — usado na regra de bloqueio de exclusão do Evento. */
    public boolean jaComecou(LocalDateTime agora) {
        return !agora.isBefore(getPeriodoInicio());
    }

    /** O horário de término já passou. */
    public boolean jaTerminou(LocalDateTime agora) {
        return !agora.isBefore(getPeriodoFim());
    }

    /** Começou e ainda não terminou — usado no registro de extras pelo assistente. */
    public boolean estaEmAndamento(LocalDateTime agora) {
        return jaComecou(agora) && !jaTerminou(agora);
    }
}
