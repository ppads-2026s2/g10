package br.edu.mackenzie.auditoriointeligente.security;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lê quem está logado a partir do token recebido no controller (@AuthenticationPrincipal Jwt). */
public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    /** O papel que veio no token (ORGANIZADOR, ASSISTENTE ou PARTICIPANTE). */
    public static boolean temPapel(Jwt jwt, PapelUsuario papel) {
        return papel.name().equals(jwt.getClaimAsString(JwtConfig.CLAIM_PAPEL));
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
