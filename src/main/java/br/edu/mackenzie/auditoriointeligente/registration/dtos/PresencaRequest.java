package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Conteúdo lido do QR Code do aluno (o código de check-in da inscrição). */
public record PresencaRequest(
        @NotBlank(message = "Código do QR Code é obrigatório") @Size(max = 64) String codigo
) {
}
