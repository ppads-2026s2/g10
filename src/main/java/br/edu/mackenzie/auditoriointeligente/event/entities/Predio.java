package br.edu.mackenzie.auditoriointeligente.event.entities;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "predios")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Predio {

// Attributes

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private boolean ativo;

    @OneToMany(mappedBy = "predio")
    private List<Espaco> espacos = new ArrayList<>();

}
