package br.edu.mackenzie.auditoriointeligente.user.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** senhaAtual pode vir vazia só para quem entrou com Microsoft e ainda não tem senha. */
public record TrocaSenhaRequest(
        String senhaAtual,
        @NotBlank(message = "Nova senha é obrigatória") @Size(min = 6, max = 72, message = "A senha precisa ter entre 6 e 72 caracteres") String novaSenha
) {
}
