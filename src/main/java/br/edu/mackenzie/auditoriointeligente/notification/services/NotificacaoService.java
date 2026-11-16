package br.edu.mackenzie.auditoriointeligente.notification.services;

import br.edu.mackenzie.auditoriointeligente.notification.entities.Notificacao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.notification.repositories.NotificacaoRepository;
import br.edu.mackenzie.auditoriointeligente.notification.services.email.EmailSolicitado;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Avisos ao usuário: grava a notificação (o "sininho" do sistema) e pede o envio do e-mail.
 * O e-mail sai só depois do commit — ver EnvioDeEmailListener.
 */
@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, ApplicationEventPublisher eventos, Clock clock) {
        this.notificacaoRepository = notificacaoRepository;
        this.eventos = eventos;
        this.clock = clock;
    }

    /** Notifica dentro do sistema e por e-mail. */
    @Transactional
    public void notificar(Usuario usuario, String titulo, String mensagem) {
        notificacaoRepository.save(new Notificacao(usuario, titulo, mensagem, clock.instant()));
        eventos.publishEvent(new EmailSolicitado(usuario.getEmail(), usuario.getNome(), titulo, mensagem));
    }

    /** Para quem não tem conta (ex.: extra registrado na porta): só e-mail. */
    public void enviarSomenteEmail(String email, String nome, String titulo, String mensagem) {
        eventos.publishEvent(new EmailSolicitado(email, nome, titulo, mensagem));
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listarDoUsuario(Long usuarioId) {
        return notificacaoRepository.findTop50ByUsuarioIdOrderByCriadaEmDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public long contarNaoLidas(Long usuarioId) {
        return notificacaoRepository.countByUsuarioIdAndLidaFalse(usuarioId);
    }

    @Transactional
    public void marcarComoLida(Long notificacaoId, Long usuarioId) {
        Notificacao notificacao = notificacaoRepository.findById(notificacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada: " + notificacaoId));
        if (!notificacao.getUsuario().getId().equals(usuarioId)) {
            throw new AcessoNegadoException("Esta notificação é de outro usuário.");
        }
        notificacao.marcarComoLida();
    }

    @Transactional
    public void marcarTodasComoLidas(Long usuarioId) {
        notificacaoRepository.marcarTodasComoLidas(usuarioId);
    }
}
