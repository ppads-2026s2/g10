package br.edu.mackenzie.auditoriointeligente.repository;

import br.edu.mackenzie.auditoriointeligente.model.Sessao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SessaoRepository extends JpaRepository<Sessao, Long> {

    /**
     * Traz todas as sessões já cadastradas no mesmo espaço, para a service checar
     * sobreposição de período em Java antes de tentar persistir (camada 1 de defesa).
     * A camada 2 (EXCLUDE CONSTRAINT no banco, ver V1__schema_inicial.sql) é quem
     * garante a regra mesmo sob concorrência.
     */
    List<Sessao> findByEspacoId(Long espacoId);

    /** Sessões de um espaço cujo período contém o instante informado — usado para
     *  calcular o status "Ocupado" em tempo real (não fica armazenado no banco). */
    @Query("select s from Sessao s where s.espaco.id = :espacoId " +
           "and (s.dataInicio < :dataRef or (s.dataInicio = :dataRef and s.horaInicio <= :horaRef)) " +
           "and (s.dataFim > :dataRef or (s.dataFim = :dataRef and s.horaFim > :horaRef))")
    List<Sessao> findSessoesEmAndamento(@Param("espacoId") Long espacoId,
                                         @Param("dataRef") java.time.LocalDate dataRef,
                                         @Param("horaRef") java.time.LocalTime horaRef);

    List<Sessao> findByEventoId(Long eventoId);
}
