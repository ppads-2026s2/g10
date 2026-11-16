package br.edu.mackenzie.auditoriointeligente.event.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EventoRequest(
        @NotBlank(message = "Título do evento é obrigatório") String titulo,
        String descricao,
        @NotNull(message = "Data de início é obrigatória") LocalDate dataInicio,
        @NotNull(message = "Data de fim é obrigatória") LocalDate dataFim
) {
}
