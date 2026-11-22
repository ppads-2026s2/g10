package br.edu.mackenzie.auditoriointeligente.material.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Bytes do arquivo de um {@link Material} (coluna bytea). Fica separado para só ser lido no download.
 * Não usar @Lob aqui: no PostgreSQL o Hibernate mapearia para "oid" em vez de "bytea".
 */
@Entity
@Table(name = "material_conteudo")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaterialConteudo {

    @Id
    @Column(name = "material_id")
    private Long materialId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id")
    private Material material;

    @Column(nullable = false)
    private byte[] conteudo;

    public MaterialConteudo(Material material, byte[] conteudo) {
        this.material = material;
        this.conteudo = conteudo;
    }
}
