package br.edu.mackenzie.auditoriointeligente.certificate.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevogacaoRequest(
        @NotBlank(message = "Informe o motivo da revogação") @Size(max = 1000) String motivo
) {
}
