package br.edu.mackenzie.auditoriointeligente.user.dtos;

/** O front guarda o token e o envia em toda chamada: "Authorization: Bearer {token}". */
public record LoginResponse(String token, UsuarioResponse usuario) {
}
