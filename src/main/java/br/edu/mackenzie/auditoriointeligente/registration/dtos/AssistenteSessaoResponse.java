package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import java.time.LocalDate;
import java.time.LocalTime;

/** Sessão do dia, vista pelo assistente na porta do evento. */
public record AssistenteSessaoResponse(
        Long sessaoId,
        String titulo,
        String eventoTitulo,
        LocalDate dataInicio,
        LocalTime horaInicio,
        LocalDate dataFim,
        LocalTime horaFim,
        String espacoNome,
        int vagas,
        long confirmadas,
        long extras,
        long vagasRestantes,
        MomentoSessao momento,
        boolean podeRegistrarExtra,
        String situacao,
        long presentes
) {
}
