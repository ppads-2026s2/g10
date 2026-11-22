package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import java.time.LocalDate;
import java.util.List;

/** Totais do evento (soma das sessões) + o detalhe de cada sessão. */
public record DashboardEventoResponse(
        Long eventoId,
        String titulo,
        LocalDate dataInicio,
        LocalDate dataFim,
        String statusExibicao,
        int totalSessoes,
        long vagas,
        long confirmadas,
        long extras,
        long emEspera,
        long canceladas,
        int ocupacaoPercentual,
        long presentes,
        List<DashboardSessaoResponse> sessoes
) {
}
