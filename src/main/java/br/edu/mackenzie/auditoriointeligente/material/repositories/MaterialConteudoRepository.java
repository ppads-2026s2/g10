package br.edu.mackenzie.auditoriointeligente.material.repositories;

import br.edu.mackenzie.auditoriointeligente.material.entities.MaterialConteudo;
import org.springframework.data.jpa.repository.JpaRepository;

/** Chave = id do material. */
public interface MaterialConteudoRepository extends JpaRepository<MaterialConteudo, Long> {
}
