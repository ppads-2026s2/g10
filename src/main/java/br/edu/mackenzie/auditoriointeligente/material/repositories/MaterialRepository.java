package br.edu.mackenzie.auditoriointeligente.material.repositories;

import br.edu.mackenzie.auditoriointeligente.material.entities.Material;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    List<Material> findBySessaoIdOrderByEnviadoEmAscIdAsc(Long sessaoId);

    boolean existsByEnviadoPorId(Long usuarioId);
}
