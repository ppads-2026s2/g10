package br.edu.mackenzie.auditoriointeligente.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Login Microsoft cancelado ou recusado: volta para a tela de login com a mensagem. */
@Component
public class LoginMicrosoftFalhaHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginMicrosoftFalhaHandler.class);

    private final String frontendUrl;

    public LoginMicrosoftFalhaHandler(@Value("${app.frontend-url:}") String frontendUrl) {
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        log.warn("Falha no login Microsoft: {}", exception.getMessage());
        String mensagem = "Não foi possível entrar com a Microsoft. Tente de novo ou use e-mail e senha.";
        response.sendRedirect(frontendUrl + "/#login-erro=" + codificar(mensagem));
    }

    /** Codifica para o endereço de forma que o JavaScript decodifique certo (espaço como %20, não "+"). */
    static String codificar(String texto) {
        return URLEncoder.encode(texto == null ? "" : texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
