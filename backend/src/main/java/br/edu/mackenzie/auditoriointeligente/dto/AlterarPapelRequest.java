package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.PapelUsuario;
import jakarta.validation.constraints.NotNull;

public record AlterarPapelRequest(@NotNull(message = "Papel é obrigatório") PapelUsuario papel) {
}
