package br.edu.mackenzie.auditoriointeligente.security;

import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Emite o token de login do sistema (o mesmo para login com senha e com Microsoft). */
@Service
public class TokenService {

    public static final String EMISSOR = "auditorio-inteligente";

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final long expiracaoHoras;

    public TokenService(JwtEncoder jwtEncoder, Clock clock,
                        @Value("${app.jwt.expiracao-horas:8}") long expiracaoHoras) {
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.expiracaoHoras = expiracaoHoras;
    }

    /**
     * O papel vai dentro do token: se um organizador mudar o papel de alguém, a mudança
     * vale a partir do próximo login dessa pessoa.
     */
    public String gerar(Usuario usuario) {
        Instant agora = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .issuedAt(agora)
                .expiresAt(agora.plus(expiracaoHoras, ChronoUnit.HOURS))
                .subject(String.valueOf(usuario.getId()))
                .claim("nome", usuario.getNome())
                .claim("email", usuario.getEmail())
                .claim(JwtConfig.CLAIM_PAPEL, usuario.getPapel().name())
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}
