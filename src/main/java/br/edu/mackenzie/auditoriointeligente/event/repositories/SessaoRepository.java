package br.edu.mackenzie.auditoriointeligente.event.repositories;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.StatusEvento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    /**
     * Carrega a sessão travando a linha no banco (SELECT ... FOR UPDATE) até o fim da transação.
     * Toda operação que mexe na ocupação (inscrever, cancelar, promover a fila, registrar extra,
     * alterar vagas) passa por aqui primeiro: assim duas pessoas nunca disputam a "última vaga"
     * ao mesmo tempo — a segunda espera a primeira terminar e já enxerga a contagem atualizada.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sessao s where s.id = :id")
    Optional<Sessao> findComBloqueioById(@Param("id") Long id);

    /** Sessões que ainda não terminaram, de eventos não cancelados — base do catálogo. */
    @Query("select s from Sessao s where s.evento.status <> :cancelado and s.dataFim >= :hoje "
            + "order by s.dataInicio, s.horaInicio")
    List<Sessao> findNaoEncerradasDeEventosAtivos(@Param("hoje") LocalDate hoje,
                                                  @Param("cancelado") StatusEvento cancelado);

    /** Sessões que acontecem (total ou parcialmente) no dia informado — tela do assistente. */
    @Query("select s from Sessao s where s.evento.status <> :cancelado "
            + "and s.dataInicio <= :dia and s.dataFim >= :dia order by s.horaInicio")
    List<Sessao> findDoDia(@Param("dia") LocalDate dia, @Param("cancelado") StatusEvento cancelado);
}
