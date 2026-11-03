package br.edu.mackenzie.auditoriointeligente.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;

/**
 * Registro do "Entrar com Microsoft" (OpenID Connect no Microsoft Entra ID, antigo Azure AD).
 *
 * Fluxo: o navegador vai para /oauth2/authorization/microsoft → login na Microsoft → volta em
 * /login/oauth2/code/microsoft → o LoginMicrosoftSucessoHandler cria/acha o usuário e devolve
 * o MESMO token JWT do login por senha. Depois disso, o resto do sistema não sabe (nem precisa
 * saber) como a pessoa entrou.
 *
 * O "tenant" define quais contas podem entrar:
 *  - common: contas pessoais (outlook/hotmail) e de organizações (inclusive Mackenzie)
 *  - organizations: só contas de organizações
 *  - o ID do tenant do Mackenzie: só contas @mackenzie / @mackenzista (exige a TI)
 *
 * Não validamos o "issuer" fixo de propósito: com common/organizations, cada organização
 * emite com o próprio endereço. A assinatura do token continua sendo verificada pelas
 * chaves públicas da Microsoft (jwkSetUri).
 */
@Configuration
@Conditional(MicrosoftLoginConfigurado.class)
public class MicrosoftLoginConfig {

    public static final String REGISTRO = "microsoft";

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.microsoft.client-id}") String clientId,
            @Value("${app.microsoft.client-secret}") String clientSecret,
            @Value("${app.microsoft.tenant:common}") String tenant) {

        String base = "https://login.microsoftonline.com/" + tenant;
        ClientRegistration microsoft = ClientRegistration.withRegistrationId(REGISTRO)
                .clientName("Microsoft")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri(base + "/oauth2/v2.0/authorize")
                .tokenUri(base + "/oauth2/v2.0/token")
                .jwkSetUri(base + "/discovery/v2.0/keys")
                .userNameAttributeName(IdTokenClaimNames.SUB)
                .build();
        return new InMemoryClientRegistrationRepository(microsoft);
    }
}
