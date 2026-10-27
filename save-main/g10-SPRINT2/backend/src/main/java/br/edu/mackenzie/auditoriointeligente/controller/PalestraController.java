package br.edu.mackenzie.auditoriointeligente.controller;

import br.edu.mackenzie.auditoriointeligente.model.Inscricao;
import br.edu.mackenzie.auditoriointeligente.model.Sessaoinscricao;
import br.edu.mackenzie.auditoriointeligente.service.PalestraService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PalestraController {

    @Autowired private PalestraService service;

    @GetMapping("/sessoes")
    public ResponseEntity<List<Sessaoinscricao>> catalogo(@RequestParam(required = false) String busca) {
        return ResponseEntity.ok(service.listarCatalogo(busca));
    }

    @PostMapping("/sessoes/{sessaoId}/inscrever")
    public ResponseEntity<String> inscrever(@RequestParam Long usuarioId, @PathVariable Long sessaoId) {
        try {
            String msg = service.inscrever(usuarioId, sessaoId);
            return ResponseEntity.ok(msg);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/inscricoes/{inscricaoId}")
    public ResponseEntity<String> cancelar(@RequestParam Long usuarioId, @PathVariable Long inscricaoId) {
        try {
            service.cancelarInscricao(usuarioId, inscricaoId);
            return ResponseEntity.ok("Inscrição cancelada com sucesso.");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/usuarios/{usuarioId}/inscricoes")
    public ResponseEntity<List<Inscricao>> minhasInscricoes(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(service.listarInscricoesDoUsuario(usuarioId));
    }

    @GetMapping("/organizador/sessoes/{sessaoId}/inscricoes")
    public ResponseEntity<List<Inscricao>> gerenciarInscricoes(
            @RequestParam Long organizadorId, 
            @PathVariable Long sessaoId) {
        try {
            List<Inscricao> lista = service.listarInscricoesPorSessao(organizadorId, sessaoId);
            return ResponseEntity.ok(lista);
        } catch (RuntimeException e) {
            return ResponseEntity.status(403).body(null);
        }
    }
}