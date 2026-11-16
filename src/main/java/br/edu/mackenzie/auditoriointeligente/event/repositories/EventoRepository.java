package br.edu.mackenzie.auditoriointeligente.event.repositories;

import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRepository extends JpaRepository<Evento, Long> {
}
