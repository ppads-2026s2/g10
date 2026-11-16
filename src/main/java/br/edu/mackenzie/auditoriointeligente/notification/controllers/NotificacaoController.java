package br.edu.mackenzie.auditoriointeligente.notification.controllers;

import br.edu.mackenzie.auditoriointeligente.notification.dtos.NotificacaoResponse;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.notification.services.NotificacaoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @GetMapping
    public List<NotificacaoResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return notificacaoService.listarDoUsuario(UsuarioLogado.id(jwt)).stream()
                .map(NotificacaoResponse::de)
                .toList();
    }

    @GetMapping("/nao-lidas")
    public Map<String, Long> naoLidas(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("quantidade", notificacaoService.contarNaoLidas(UsuarioLogado.id(jwt)));
    }

    @PostMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarComoLida(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        notificacaoService.marcarComoLida(id, UsuarioLogado.id(jwt));
    }

    @PostMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTodasComoLidas(@AuthenticationPrincipal Jwt jwt) {
        notificacaoService.marcarTodasComoLidas(UsuarioLogado.id(jwt));
    }
}
