package br.edu.mackenzie.auditoriointeligente.user.dtos;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        PapelUsuario papel,
        boolean temSenha,
        boolean contaMicrosoft
) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPapel(),
                usuario.temSenha(),
                usuario.getMicrosoftId() != null
        );
    }
}
