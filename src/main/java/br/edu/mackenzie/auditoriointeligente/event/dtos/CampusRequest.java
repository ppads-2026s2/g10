package br.edu.mackenzie.auditoriointeligente.event.dtos;

import jakarta.validation.constraints.NotBlank;

public record CampusRequest(
        @NotBlank(message = "Nome do campus é obrigatório") String nome,
        String cidade,
        Boolean ativo
) {
}
