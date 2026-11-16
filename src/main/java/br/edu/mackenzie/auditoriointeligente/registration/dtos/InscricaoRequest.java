package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import jakarta.validation.constraints.NotNull;

public record InscricaoRequest(@NotNull(message = "Sessão é obrigatória") Long sessaoId) {
}
