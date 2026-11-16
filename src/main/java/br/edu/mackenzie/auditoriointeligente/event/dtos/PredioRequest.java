package br.edu.mackenzie.auditoriointeligente.event.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PredioRequest(
        @NotNull(message = "Campus é obrigatório") Long campusId,
        @NotBlank(message = "Nome do prédio é obrigatório") String nome,
        Boolean ativo
) {
}
