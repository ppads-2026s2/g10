package br.edu.mackenzie.auditoriointeligente.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Lê quem está logado a partir do token recebido no controller (@AuthenticationPrincipal Jwt). */
public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
