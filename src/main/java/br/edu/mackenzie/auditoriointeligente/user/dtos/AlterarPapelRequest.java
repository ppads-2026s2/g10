package br.edu.mackenzie.auditoriointeligente.user.dtos;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import jakarta.validation.constraints.NotNull;

public record AlterarPapelRequest(@NotNull(message = "Papel é obrigatório") PapelUsuario papel) {
}
