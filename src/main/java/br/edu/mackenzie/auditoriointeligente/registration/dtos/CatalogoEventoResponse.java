package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import java.time.LocalDate;

public record CatalogoEventoResponse(
        Long id,
        String titulo,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        long sessoesDisponiveis
) {
}
