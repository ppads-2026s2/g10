package br.edu.mackenzie.auditoriointeligente.user.controllers;

import br.edu.mackenzie.auditoriointeligente.user.services.ExclusaoUsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import br.edu.mackenzie.auditoriointeligente.user.dtos.AlterarPapelRequest;
import br.edu.mackenzie.auditoriointeligente.user.dtos.UsuarioResponse;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.user.services.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Só ORGANIZADOR (ver SecurityConfig): lista usuários e muda papéis (ex.: tornar alguém ASSISTENTE). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final ExclusaoUsuarioService exclusaoUsuarioService;

    public UsuarioController(UsuarioService usuarioService, ExclusaoUsuarioService exclusaoUsuarioService) {
        this.usuarioService = usuarioService;
        this.exclusaoUsuarioService = exclusaoUsuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listarTodos().stream().map(UsuarioResponse::de).toList();
    }

    @PutMapping("/{id}/papel")
    public UsuarioResponse alterarPapel(@PathVariable Long id, @RequestBody @Valid AlterarPapelRequest request,
                                        @AuthenticationPrincipal Jwt jwt) {
        return UsuarioResponse.de(usuarioService.alterarPapel(id, request.papel(), UsuarioLogado.id(jwt)));
    }

    /** Exclui a conta (regras em ExclusaoUsuarioService). Só ORGANIZADOR (rotas /api/usuarios/**). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        exclusaoUsuarioService.excluir(id, UsuarioLogado.id(jwt));
    }
}
