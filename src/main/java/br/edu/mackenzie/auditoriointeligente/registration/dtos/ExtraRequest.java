package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** nome só é obrigatório quando o e-mail não tem conta no sistema (a service confere). */
public record ExtraRequest(
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") @Size(max = 254) String email,
        @Size(max = 150) String nome
) {
}
