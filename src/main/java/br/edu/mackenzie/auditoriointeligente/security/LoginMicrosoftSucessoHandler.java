package br.edu.mackenzie.auditoriointeligente.security;

import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.services.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;

/**
 * Depois que a Microsoft confirma quem é a pessoa: cria/acha o usuário, gera o token do sistema
 * e devolve o navegador para o front com o token no "#" do endereço.
 *
 * O token vai depois do "#" (fragmento) porque essa parte do endereço nunca é enviada a nenhum
 * servidor — não aparece em log de acesso.
 */
@Component
public class LoginMicrosoftSucessoHandler implements AuthenticationSuccessHandler {

    private final UsuarioService usuarioService;
    private final TokenService tokenService;
    private final String frontendUrl;

    public LoginMicrosoftSucessoHandler(UsuarioService usuarioService, TokenService tokenService,
                                        @Value("${app.frontend-url:}") String frontendUrl) {
        this.usuarioService = usuarioService;
        this.tokenService = tokenService;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OidcUser contaMicrosoft = (OidcUser) authentication.getPrincipal();

        // "oid" é o identificador fixo da pessoa no Entra ID; "sub" é o reserva.
        String microsoftId = contaMicrosoft.getClaimAsString("oid");
        if (!StringUtils.hasText(microsoftId)) {
            microsoftId = contaMicrosoft.getSubject();
        }
        // Nem toda conta manda "email"; nesse caso o "preferred_username" costuma ser o e-mail
        // (para contas do Mackenzie, algo como RA@mackenzista.com.br).
        String email = StringUtils.hasText(contaMicrosoft.getEmail())
                ? contaMicrosoft.getEmail()
                : contaMicrosoft.getPreferredUsername();

        Usuario usuario;
        try {
            usuario = usuarioService.entrarComMicrosoft(microsoftId, email, contaMicrosoft.getFullName());
        } catch (RuntimeException e) {
            descartarSessao(request);
            response.sendRedirect(frontendUrl + "/#login-erro=" + LoginMicrosoftFalhaHandler.codificar(e.getMessage()));
            return;
        }
        String token = tokenService.gerar(usuario);

        descartarSessao(request);
        response.sendRedirect(frontendUrl + "/#login-microsoft=" + LoginMicrosoftFalhaHandler.codificar(token));
    }

    /**
     * O login Microsoft precisou de uma sessão no servidor só durante o vai-e-volta.
     * A partir daqui vale apenas o token, então a sessão é descartada.
     */
    private void descartarSessao(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
