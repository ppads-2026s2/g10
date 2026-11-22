package br.edu.mackenzie.auditoriointeligente.certificate.services;

import br.edu.mackenzie.auditoriointeligente.certificate.dtos.EmissaoCertificadosResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EventoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.notification.services.NotificacaoService;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Emissão e consulta de certificados.
 *
 * <ul>
 *   <li><b>Sessão</b>: quem teve presença registrada (inscrição CONFIRMADA) recebe o certificado
 *       {@code app.certificado.atraso-emissao-minutos} depois do fim da sessão (padrão: 60).</li>
 *   <li><b>Evento</b>: quem teve presença em TODAS as sessões do evento recebe também o
 *       certificado do evento, com a soma das cargas horárias, depois que a última sessão termina.
 *       Só para eventos com pelo menos {@code app.certificado.minimo-sessoes-evento} sessões
 *       (padrão: 2; com uma sessão só, ele repetiria o certificado da sessão).</li>
 *   <li>Evento cancelado não gera certificado.</li>
 *   <li>No máximo um certificado por inscrição e um de evento por pessoa (RN10), garantido também
 *       por índices únicos no banco. Certificado revogado não é reemitido.</li>
 * </ul>
 *
 * A emissão roda pela tarefa agendada (EmissaoAutomaticaCertificados) ou pelo organizador.
 * Cada certificado é emitido na sua própria transação: se um falhar, os outros seguem.
 */
@Service
public class CertificadoService {

    private static final Logger log = LoggerFactory.getLogger(CertificadoService.class);
    private static final int TENTATIVAS_DE_CODIGO = 5;

    private final CertificadoRepository certificadoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final SessaoRepository sessaoRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;
    private final GeradorCodigoCertificado geradorCodigo;
    private final GeradorPdfCertificado geradorPdf;
    private final TransactionOperations transacao;
    private final Clock clock;
    private final Duration atrasoEmissao;
    private final int minimoSessoesEvento;

    public CertificadoService(CertificadoRepository certificadoRepository, InscricaoRepository inscricaoRepository,
                              SessaoRepository sessaoRepository, EventoRepository eventoRepository,
                              UsuarioRepository usuarioRepository, NotificacaoService notificacaoService,
                              GeradorCodigoCertificado geradorCodigo, GeradorPdfCertificado geradorPdf,
                              TransactionOperations transacao, Clock clock,
                              @Value("${app.certificado.atraso-emissao-minutos:60}") long atrasoEmissaoMinutos,
                              @Value("${app.certificado.minimo-sessoes-evento:2}") int minimoSessoesEvento) {
        this.certificadoRepository = certificadoRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.sessaoRepository = sessaoRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
        this.geradorCodigo = geradorCodigo;
        this.geradorPdf = geradorPdf;
        this.transacao = transacao;
        this.clock = clock;
        this.atrasoEmissao = Duration.ofMinutes(atrasoEmissaoMinutos);
        this.minimoSessoesEvento = minimoSessoesEvento;
    }

    // ------------------------------------------------------------------
    // Emissão
    // ------------------------------------------------------------------

    /** Emite tudo o que já pode ser emitido (sessões e eventos). Não chamar dentro de outra transação. */
    public EmissaoCertificadosResponse emitirPendentes() {
        LocalDateTime limite = LocalDateTime.now(clock).minus(atrasoEmissao);
        int deSessao = 0;
        int deEvento = 0;
        int falhas = 0;

        List<Long> inscricoes = transacao.execute(s -> certificadoRepository.inscricoesAguardandoCertificado(limite));
        for (Long inscricaoId : inscricoes) {
            try {
                if (Boolean.TRUE.equals(transacao.execute(s -> emitirDaSessao(inscricaoId, limite)))) {
                    deSessao++;
                }
            } catch (RuntimeException e) {
                falhas++;
                log.warn("Não foi possível emitir o certificado da inscrição {}: {}", inscricaoId, e.getMessage());
            }
        }

        List<Object[]> participantes = transacao.execute(
                s -> certificadoRepository.participantesAguardandoCertificadoDeEvento(limite, minimoSessoesEvento));
        for (Object[] linha : participantes) {
            Long eventoId = ((Number) linha[0]).longValue();
            Long usuarioId = ((Number) linha[1]).longValue();
            try {
                if (Boolean.TRUE.equals(transacao.execute(s -> emitirDoEvento(eventoId, usuarioId, limite)))) {
                    deEvento++;
                }
            } catch (RuntimeException e) {
                falhas++;
                log.warn("Não foi possível emitir o certificado do evento {} para o usuário {}: {}",
                        eventoId, usuarioId, e.getMessage());
            }
        }

        if (deSessao + deEvento + falhas > 0) {
            log.info("Certificados emitidos: {} de sessão, {} de evento, {} falha(s).", deSessao, deEvento, falhas);
        }
        return new EmissaoCertificadosResponse(deSessao, deEvento, falhas);
    }

    /**
     * Emite o certificado da sessão para uma inscrição, conferindo de novo todas as regras (a lista
     * de pendentes pode ter mudado). Devolve false se não for mais o caso de emitir.
     */
    boolean emitirDaSessao(Long inscricaoId, LocalDateTime limite) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId).orElse(null);
        if (inscricao == null
                || inscricao.getUsuario() == null
                || inscricao.getStatus() != StatusInscricao.CONFIRMADA
                || !inscricao.temPresenca()
                || inscricao.getSessao().getEvento().isCancelado()
                || inscricao.getSessao().getPeriodoFim().isAfter(limite)
                || certificadoRepository.existsByInscricaoId(inscricaoId)) {
            return false;
        }
        Certificado certificado = certificadoRepository.save(
                Certificado.daSessao(inscricao, codigoUnico(), clock.instant()));
        avisar(certificado, "\"" + certificado.getTituloSessao() + "\" (" + certificado.getTituloEvento() + ")");
        return true;
    }

    /** Emite o certificado do evento se a pessoa teve presença em todas as sessões dele. */
    boolean emitirDoEvento(Long eventoId, Long usuarioId, LocalDateTime limite) {
        Evento evento = eventoRepository.findById(eventoId).orElse(null);
        if (evento == null || evento.isCancelado()
                || certificadoRepository.existsByTipoAndEventoIdAndUsuarioId(TipoCertificado.EVENTO, eventoId, usuarioId)) {
            return false;
        }
        List<Sessao> sessoes = sessaoRepository.findByEventoId(eventoId);
        if (sessoes.size() < minimoSessoesEvento || sessoes.stream().anyMatch(s -> s.getPeriodoFim().isAfter(limite))) {
            return false;
        }
        Set<Long> sessoesComPresenca = inscricaoRepository
                .findComPresencaDoUsuarioNoEvento(usuarioId, eventoId, StatusInscricao.CONFIRMADA).stream()
                .map(i -> i.getSessao().getId())
                .collect(Collectors.toSet());
        boolean assistiuTodas = sessoes.stream().allMatch(s -> sessoesComPresenca.contains(s.getId()));
        if (!assistiuTodas) {
            return false;
        }
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) {
            return false;
        }
        Certificado certificado = certificadoRepository.save(
                Certificado.doEvento(usuario, evento, sessoes, codigoUnico(), clock.instant()));
        avisar(certificado, "o evento \"" + certificado.getTituloEvento() + "\"");
        return true;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Certificado> listarDoUsuario(Long usuarioId) {
        return certificadoRepository.findByUsuarioIdOrderByEmitidoEmDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<Certificado> listarDoEvento(Long eventoId) {
        if (!eventoRepository.existsById(eventoId)) {
            throw new RecursoNaoEncontradoException("Evento não encontrado: " + eventoId);
        }
        return certificadoRepository.findByEventoIdOrderByTipoAscNomeParticipanteAsc(eventoId);
    }

    /** PDF do certificado. Só o dono ou um organizador; certificado revogado não é baixado. */
    @Transactional(readOnly = true)
    public Certificado buscarParaDownload(Long certificadoId, Long usuarioId, boolean organizador) {
        Certificado certificado = buscarPorId(certificadoId);
        if (!organizador && !certificado.pertenceA(usuarioId)) {
            throw new AcessoNegadoException("Este certificado é de outra pessoa.");
        }
        if (certificado.isRevogado()) {
            throw new RegraDeNegocioException("Este certificado foi revogado e não pode mais ser baixado.");
        }
        return certificado;
    }

    public byte[] gerarPdf(Certificado certificado) {
        return geradorPdf.gerar(certificado);
    }

    /** Conferência pública pelo código impresso no certificado. */
    @Transactional(readOnly = true)
    public Certificado verificar(String codigo) {
        return certificadoRepository.findByCodigo(GeradorCodigoCertificado.normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "O código informado não corresponde a nenhum certificado emitido."));
    }

    // ------------------------------------------------------------------
    // Organizador
    // ------------------------------------------------------------------

    @Transactional
    public Certificado revogar(Long certificadoId, String motivo, Long organizadorId) {
        Certificado certificado = buscarPorId(certificadoId);
        if (certificado.isRevogado()) {
            throw new RegraDeNegocioException("Este certificado já foi revogado.");
        }
        Usuario organizador = usuarioRepository.findById(organizadorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + organizadorId));
        certificado.revogar(organizador, motivo, clock.instant());
        return certificado;
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Certificado buscarPorId(Long certificadoId) {
        return certificadoRepository.findById(certificadoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Certificado não encontrado: " + certificadoId));
    }

    private String codigoUnico() {
        for (int tentativa = 0; tentativa < TENTATIVAS_DE_CODIGO; tentativa++) {
            String codigo = geradorCodigo.gerar();
            if (!certificadoRepository.existsByCodigo(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código de certificado único.");
    }

    private void avisar(Certificado certificado, String referente) {
        notificacaoService.notificar(certificado.getUsuario(),
                "Certificado disponível",
                "Seu certificado de " + referente + " está disponível em \"Meus certificados\".\n"
                        + "Código de verificação: " + certificado.getCodigo());
    }
}
