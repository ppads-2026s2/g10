package br.edu.mackenzie.auditoriointeligente.event.repositories;

import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredioRepository extends JpaRepository<Predio, Long> {}
