package br.edu.mackenzie.auditoriointeligente.user.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
        @NotBlank(message = "Nome é obrigatório") @Size(max = 150) String nome,
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") @Size(max = 254) String email,
        @NotBlank(message = "Senha é obrigatória") @Size(min = 6, max = 72, message = "A senha precisa ter entre 6 e 72 caracteres") String senha
) {
}
