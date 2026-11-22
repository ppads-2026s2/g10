package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** E-mail da conta de quem chegou na porta (é preciso ter conta para participar). */
public record ExtraRequest(
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") @Size(max = 254) String email
) {
}
