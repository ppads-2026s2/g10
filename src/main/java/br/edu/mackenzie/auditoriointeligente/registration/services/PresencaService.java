package br.edu.mackenzie.auditoriointeligente.registration.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Presença dos alunos nas sessões.
 *
 * <ul>
 *   <li><b>QR Code</b>: o aluno mostra o QR da inscrição e o assistente (ou organizador) lê.
 *       Vale de {@code app.presenca.antecedencia-minutos} antes do início até o fim da sessão.</li>
 *   <li><b>Lista de chamada</b>: plano B, marcando pela lista de inscritos. Vale do mesmo início
 *       até {@code app.presenca.prazo-chamada-horas} depois do fim, para corrigir esquecimentos.</li>
 *   <li>Só inscrição CONFIRMADA de quem tem conta. Uma presença por inscrição.</li>
 *   <li>Só o organizador remove uma presença, e só enquanto não houver certificado válido que
 *       dependa dela (revogue o certificado antes).</li>
 * </ul>
 *
 * Toda operação trava a sessão no banco antes de carregar a inscrição (como InscricaoService),
 * então duas leituras simultâneas do mesmo QR não registram a presença duas vezes.
 */
@Service
public class PresencaService {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final InscricaoRepository inscricaoRepository;
    private final SessaoRepository sessaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CertificadoRepository certificadoRepository;
    private final Clock clock;
    private final Duration antecedencia;
    private final Duration prazoChamada;

    public PresencaService(InscricaoRepository inscricaoRepository, SessaoRepository sessaoRepository,
                           UsuarioRepository usuarioRepository, CertificadoRepository certificadoRepository,
                           Clock clock,
                           @Value("${app.presenca.antecedencia-minutos:30}") long antecedenciaMinutos,
                           @Value("${app.presenca.prazo-chamada-horas:24}") long prazoChamadaHoras) {
        this.inscricaoRepository = inscricaoRepository;
        this.sessaoRepository = sessaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.certificadoRepository = certificadoRepository;
        this.clock = clock;
        this.antecedencia = Duration.ofMinutes(antecedenciaMinutos);
        this.prazoChamada = Duration.ofHours(prazoChamadaHoras);
    }

    // ------------------------------------------------------------------
    // Aluno
    // ------------------------------------------------------------------

    /** Dados para o aluno mostrar o QR Code. Só o dono da inscrição, e só se ela estiver confirmada. */
    @Transactional(readOnly = true)
    public Inscricao inscricaoParaCheckin(Long inscricaoId, Long usuarioId) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada: " + inscricaoId));
        if (!inscricao.pertenceA(usuarioId)) {
            throw new AcessoNegadoException("Esta inscrição é de outra pessoa.");
        }
        if (inscricao.getStatus() != StatusInscricao.CONFIRMADA) {
            throw new RegraDeNegocioException(inscricao.getStatus() == StatusInscricao.EM_ESPERA
                    ? "Você está na fila de espera: o QR Code fica disponível quando a inscrição for confirmada."
                    : "Esta inscrição foi cancelada.");
        }
        return inscricao;
    }

    // ------------------------------------------------------------------
    // Assistente / organizador
    // ------------------------------------------------------------------

    /** Leitura do QR Code na porta. */
    @Transactional
    public Inscricao registrarPorQrCode(String codigo, Long responsavelId) {
        UUID uuid = lerCodigo(codigo);
        Long sessaoId = inscricaoRepository.findSessaoIdPorCodigoCheckin(uuid)
                .orElseThrow(() -> new RegraDeNegocioException("QR Code não corresponde a nenhuma inscrição."));
        travarSessao(sessaoId);
        Inscricao inscricao = inscricaoRepository.findByCodigoCheckin(uuid)
                .orElseThrow(() -> new RegraDeNegocioException("QR Code não corresponde a nenhuma inscrição."));
        return registrar(inscricao, responsavelId, false);
    }

    /** Lista de chamada: marca a presença a partir da lista de inscritos da sessão. */
    @Transactional
    public Inscricao registrarPorChamada(Long inscricaoId, Long responsavelId) {
        return registrar(carregarComSessaoTravada(inscricaoId), responsavelId, true);
    }

    /** Inscritos confirmados da sessão, em ordem alfabética, para a lista de chamada. */
    @Transactional(readOnly = true)
    public List<Inscricao> listaDeChamada(Long sessaoId) {
        if (!sessaoRepository.existsById(sessaoId)) {
            throw new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId);
        }
        return inscricaoRepository.findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(sessaoId, StatusInscricao.CONFIRMADA)
                .stream()
                .sorted(Comparator.comparing(i -> i.getNomeParticipante().toLowerCase()))
                .toList();
    }

    // ------------------------------------------------------------------
    // Organizador
    // ------------------------------------------------------------------

    /** Desfaz uma presença marcada por engano. */
    @Transactional
    public Inscricao removerPresenca(Long inscricaoId) {
        Inscricao inscricao = carregarComSessaoTravada(inscricaoId);
        if (!inscricao.temPresenca()) {
            throw new RegraDeNegocioException("Esta inscrição não tem presença registrada.");
        }
        if (certificadoRepository.existsByInscricaoIdAndRevogadoEmIsNull(inscricaoId)) {
            throw new RegraDeNegocioException("O certificado desta sessão já foi emitido. "
                    + "Revogue o certificado antes de remover a presença.");
        }
        if (certificadoRepository.existsByTipoAndEventoIdAndUsuarioIdAndRevogadoEmIsNull(TipoCertificado.EVENTO,
                inscricao.getSessao().getEvento().getId(), inscricao.getUsuario().getId())) {
            throw new RegraDeNegocioException("O certificado do evento já foi emitido para esta pessoa. "
                    + "Revogue o certificado do evento antes de remover a presença.");
        }
        inscricao.removerPresenca();
        return inscricao;
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Inscricao registrar(Inscricao inscricao, Long responsavelId, boolean porChamada) {
        Sessao sessao = inscricao.getSessao();
        LocalDateTime agora = LocalDateTime.now(clock);

        if (sessao.getEvento().isCancelado()) {
            throw new RegraDeNegocioException("O evento desta sessão foi cancelado.");
        }
        if (inscricao.getUsuario() == null) {
            throw new RegraDeNegocioException("Esta inscrição não tem conta no sistema: não é possível registrar presença.");
        }
        switch (inscricao.getStatus()) {
            case EM_ESPERA -> throw new RegraDeNegocioException(inscricao.getNomeParticipante()
                    + " está na fila de espera, sem vaga confirmada. Se ainda houver vaga, registre como extra.");
            case CANCELADA -> throw new RegraDeNegocioException(
                    "A inscrição de " + inscricao.getNomeParticipante() + " foi cancelada.");
            case CONFIRMADA -> { }
        }
        if (inscricao.temPresenca()) {
            throw new RegraDeNegocioException("A presença de " + inscricao.getNomeParticipante()
                    + " já foi registrada em " + formatar(inscricao.getPresenteEm()) + ".");
        }

        LocalDateTime abre = sessao.getPeriodoInicio().minus(antecedencia);
        if (agora.isBefore(abre)) {
            throw new RegraDeNegocioException("O registro de presença abre em " + abre.format(DATA_HORA)
                    + " (" + antecedencia.toMinutes() + " minutos antes do início da sessão).");
        }
        LocalDateTime fecha = porChamada ? sessao.getPeriodoFim().plus(prazoChamada) : sessao.getPeriodoFim();
        if (agora.isAfter(fecha)) {
            throw new RegraDeNegocioException("O prazo para registrar presença nesta sessão terminou em "
                    + fecha.format(DATA_HORA) + "."
                    + (porChamada ? "" : " Ainda é possível marcar pela lista de chamada."));
        }

        Usuario responsavel = usuarioRepository.findById(responsavelId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + responsavelId));
        inscricao.registrarPresenca(responsavel, clock.instant());
        return inscricao;
    }

    private UUID lerCodigo(String codigo) {
        try {
            return UUID.fromString(codigo.trim());
        } catch (IllegalArgumentException e) {
            throw new RegraDeNegocioException("QR Code inválido: não é um código de inscrição deste sistema.");
        }
    }

    private Sessao travarSessao(Long sessaoId) {
        return sessaoRepository.findComBloqueioById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId));
    }

    private Inscricao carregarComSessaoTravada(Long inscricaoId) {
        Long sessaoId = inscricaoRepository.findSessaoIdDaInscricao(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada: " + inscricaoId));
        travarSessao(sessaoId);
        return inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada: " + inscricaoId));
    }

    private String formatar(Instant instante) {
        return LocalDateTime.ofInstant(instante, clock.getZone()).format(DATA_HORA);
    }
}
