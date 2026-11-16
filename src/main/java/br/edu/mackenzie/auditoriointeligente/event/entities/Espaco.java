package br.edu.mackenzie.auditoriointeligente.event.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name="espaco")
@Getter @Setter
public class Espaco {

// Attriutes

    @Id @GeneratedValue (strategy = GenerationType.SEQUENCE)
    private Long id;

    @Column(nullable = false)
    private String nome;

    private Integer capacidade;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoEspaco tipoEspaco = TipoEspaco.PRESENCIAL;

    @ManyToOne
    @JoinColumn(name = "predio_id")
    private Predio predio;

}
