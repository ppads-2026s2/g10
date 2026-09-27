package br.edu.mackenzie.auditoriointeligente.repository;

import br.edu.mackenzie.auditoriointeligente.model.Predio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PredioRepository extends JpaRepository<Predio, Long> {
    List<Predio> findByCampusId(Long campusId);
}
