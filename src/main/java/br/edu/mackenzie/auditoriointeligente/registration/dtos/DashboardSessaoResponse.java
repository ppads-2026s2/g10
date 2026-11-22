package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;

import java.time.LocalDate;
import java.time.LocalTime;

public record DashboardSessaoResponse(
        Long sessaoId,
        String titulo,
        TipoSessao tipo,
        LocalDate dataInicio,
        LocalTime horaInicio,
        LocalDate dataFim,
        LocalTime horaFim,
        String espacoNome,
        int vagas,
        long confirmadas,
        long extras,
        long emEspera,
        long canceladas,
        long vagasRestantes,
        MomentoSessao momento,
        long presentes
) {
}
