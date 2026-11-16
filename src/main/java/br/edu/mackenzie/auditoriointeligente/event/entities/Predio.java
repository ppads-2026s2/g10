package br.edu.mackenzie.auditoriointeligente.event.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "predio")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Predio {

// Attributes

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "campus_id", nullable = false)
    private Campus campus;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private boolean ativo = true;

    /**
     * Espaços deste prédio. Lado inverso da relação: quem grava o vínculo é
     * {@link Espaco#setPredio(Predio)} (coluna espaco.predio_id).
     */
    @OneToMany(mappedBy = "predio")
    @Setter(AccessLevel.NONE)
    private List<Espaco> espacos = new ArrayList<>();

// Constructor

    public Predio(Campus campus, String nome) {
        this.campus = campus;
        this.nome = nome;
    }
}
