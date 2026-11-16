package br.edu.mackenzie.auditoriointeligente.event.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.enums.StatusEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "espaco")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Espaco {

// Attributes

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoEspaco tipo;

    /** Nulo para espaço ONLINE (não fica em prédio nenhum). */
    @ManyToOne
    @JoinColumn(name = "predio_id")
    private Predio predio;

    /** Nulo quando não há limite físico (ex.: espaço ONLINE). */
    private Integer capacidade;

    // Mapeia explicitamente para o tipo array nativo do Postgres (text[]) — sem essa
    // anotação, o Hibernate pode não saber converter List<String> corretamente.
    // Nunca nulo: a coluna é NOT NULL no banco (V1). Sem recursos = lista vazia.
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "recursos", nullable = false)
    @Setter(AccessLevel.NONE)
    private List<String> recursos = new ArrayList<>();

    @Column(name = "plataforma_online", length = 80)
    private String plataformaOnline;

    @Column(name = "link_online", length = 500)
    private String linkOnline;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private StatusEspaco status = StatusEspaco.ATIVO;

    private String observacao;

// Constructor

    public Espaco(String nome, TipoEspaco tipo) {
        this.nome = nome;
        this.tipo = tipo;
    }

// Methods

    /** Copia a lista recebida; nulo vira lista vazia (a coluna é NOT NULL). */
    public void setRecursos(List<String> recursos) {
        this.recursos = recursos == null ? new ArrayList<>() : new ArrayList<>(recursos);
    }

    /** Checagem de negócio usada pela SessaoService para saber se este espaço entra na regra de conflito. */
    public boolean participaDeChecagemDeConflito() {
        return tipo != TipoEspaco.ONLINE;
    }
}
