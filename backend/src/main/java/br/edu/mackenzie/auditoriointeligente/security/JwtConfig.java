package br.edu.mackenzie.auditoriointeligente.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Peças do login por token (JWT).
 *
 * Por que JWT e não sessão/cookie? O front definitivo vai rodar separado do backend
 * (React/Next em outro endereço). Com token no cabeçalho "Authorization: Bearer ...",
 * o mesmo login serve para o front simples de agora e para o front separado depois.
 *
 * O token é assinado com HMAC-SHA256 usando o segredo JWT_SECRET. Quem não tem o segredo
 * não consegue forjar um token (por exemplo, se dar o papel de ORGANIZADOR).
 */
@Configuration
public class JwtConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtConfig.class);
    static final String SEGREDO_DE_DESENVOLVIMENTO = "segredo-de-desenvolvimento-troque-em-producao";

    /** Nome do campo do token que guarda o papel do usuário. */
    public static final String CLAIM_PAPEL = "papel";

    @Bean
    public SecretKey chaveDeAssinaturaJwt(@Value("${app.jwt.secret}") String segredo) {
        if (SEGREDO_DE_DESENVOLVIMENTO.equals(segredo)) {
            log.warn("JWT_SECRET não definido: usando o segredo de desenvolvimento. "
                    + "Defina a variável JWT_SECRET no Render antes de colocar em produção!");
        }
        // SHA-256 transforma um segredo de qualquer tamanho nos 32 bytes exigidos pelo HS256.
        try {
            byte[] chave = MessageDigest.getInstance("SHA-256").digest(segredo.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(chave, "HmacSHA256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível nesta JVM", e);
        }
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey chaveDeAssinaturaJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveDeAssinaturaJwt));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey chaveDeAssinaturaJwt) {
        return NimbusJwtDecoder.withSecretKey(chaveDeAssinaturaJwt).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Converte o campo "papel" do token em ROLE_ORGANIZADOR / ROLE_ASSISTENTE / ROLE_PARTICIPANTE. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter papeis = new JwtGrantedAuthoritiesConverter();
        papeis.setAuthoritiesClaimName(CLAIM_PAPEL);
        papeis.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(papeis);
        return conversor;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
