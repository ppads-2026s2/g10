package br.edu.mackenzie.auditoriointeligente.service;

import br.edu.mackenzie.auditoriointeligente.model.Inscricao;
import br.edu.mackenzie.auditoriointeligente.model.Sessao;
import br.edu.mackenzie.auditoriointeligente.model.Sessaoinscricao;
import br.edu.mackenzie.auditoriointeligente.model.Usuario;
import br.edu.mackenzie.auditoriointeligente.repository.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.repository.SessaoRepositoryinscricao;
import br.edu.mackenzie.auditoriointeligente.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PalestraService {

    @Autowired
    private SessaoRepositoryinscricao sessaoRepositoryinscricao;

    @Autowired
    private InscricaoRepository inscricaoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    // 1. Listar catálogo de sessões (com filtro de busca ou apenas futuras)
    public List<Sessaoinscricao> listarCatalogo(String termoBusca) {
        if (termoBusca != null && !termoBusca.trim().isEmpty()) {
            return sessaoRepositoryinscricao.findByTituloContainingIgnoreCase(termoBusca);
        }
        return sessaoRepositoryinscricao.findByDataInicioAfter(LocalDateTime.now());
    }

    // 2. Realizar inscrição (com controle de capacidade e fila de espera)
    @Transactional
    public String inscrever(Long usuarioId, Long sessaoId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        
        Sessaoinscricao sessao = sessaoRepositoryinscricao.findById(sessaoId)
                .orElseThrow(() -> new RuntimeException("Sessão não encontrada."));

        // Prevenção de inscrições duplicadas ativas
        boolean jaInscrito = inscricaoRepository.existsByUsuarioIdAndSessaoIdAndStatusNot(
                usuarioId, sessaoId, Inscricao.StatusInscricao.CANCELADA
        );
        if (jaInscrito) {
            throw new RuntimeException("Você já possui uma inscrição ativa nesta sessão.");
        }

        // Verifica capacidade atual
        long confirmadas = inscricaoRepository.countBySessaoIdAndStatus(sessaoId, Inscricao.StatusInscricao.CONFIRMADA);
        
        Inscricao.StatusInscricao status = confirmadas < sessao.getCapacidadeMaxima() 
            ? Inscricao.StatusInscricao.CONFIRMADA 
            : Inscricao.StatusInscricao.FILA_DE_ESPERA;

        Inscricao inscricao = new Inscricao();
        inscricao.setUsuario(usuario);
        inscricao.setSessao(sessao);
        inscricao.setStatus(status);
        inscricaoRepository.save(inscricao);

        return status == Inscricao.StatusInscricao.CONFIRMADA 
            ? "Inscrição confirmada com sucesso!" 
            : "Vagas esgotadas. Você foi adicionado à fila de espera.";
    }

    // 3. Cancelar inscrição (com promoção automática da fila de espera)
    @Transactional
    public void cancelarInscricao(Long usuarioId, Long inscricaoId) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RuntimeException("Inscrição não encontrada."));

        if (!inscricao.getUsuario().getId().equals(usuarioId)) {
            throw new RuntimeException("Acesso negado: esta inscrição não pertence ao usuário logado.");
        }

        Inscricao.StatusInscricao statusAnterior = inscricao.getStatus();
        inscricao.setStatus(Inscricao.StatusInscricao.CANCELADA);
        inscricaoRepository.save(inscricao);

        // Se a vaga cancelada era confirmada, promove o primeiro da fila de espera
        if (statusAnterior == Inscricao.StatusInscricao.CONFIRMADA) {
            List<Inscricao> fila = inscricaoRepository.findBySessaoIdAndStatusOrderByDataInscricaoAsc(
                inscricao.getSessao().getId(), Inscricao.StatusInscricao.FILA_DE_ESPERA
            );

            if (!fila.isEmpty()) {
                Inscricao proximo = fila.get(0);
                proximo.setStatus(Inscricao.StatusInscricao.CONFIRMADA);
                inscricaoRepository.save(proximo);
            }
        }
    }

    // 4. Área "Minhas Inscrições"
    public List<Inscricao> listarInscricoesDoUsuario(Long usuarioId) {
        return inscricaoRepository.findByUsuarioId(usuarioId);
    }

    // 5. Gerenciamento do Organizador (Listar inscritos de uma sessão)
    public List<Inscricao> listarInscricoesPorSessao(Long organizadorId, Long sessaoId) {
        Usuario organizador = usuarioRepository.findById(organizadorId)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));

        if (organizador.getRole() != Usuario.Role.ORGANIZADOR) {
            throw new RuntimeException("Acesso restrito: apenas organizadores podem gerenciar as inscrições.");
        }

        return inscricaoRepository.findBySessaoId(sessaoId);
    }
}