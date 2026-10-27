package br.edu.mackenzie.auditoriointeligente.repository;

import br.edu.mackenzie.auditoriointeligente.model.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRepository extends JpaRepository<Evento, Long> {
}
