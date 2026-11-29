package br.edu.mackenzie.auditoriointeligente.registration.services;

import br.edu.mackenzie.auditoriointeligente.notification.services.NotificacaoService;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Regras de inscrição por sessão (Sprint 3).
 *
 * <ul>
 *   <li><b>Capacidade</b>: nunca há mais confirmados do que vagas. Toda operação que mexe na
 *       ocupação trava a linha da sessão no banco antes de contar (ver
 *       SessaoRepository#findComBloqueioById), então duas pessoas não pegam a mesma última vaga.</li>
 *   <li><b>Duplicidade (RN06)</b>: uma pessoa tem no máximo uma inscrição ativa por sessão.
 *       Checado aqui (mensagem amigável) e por índice único no banco (garantia).</li>
 *   <li><b>Fila de espera (RN05)</b>: sessão lotada → a inscrição entra EM_ESPERA. Quando abre
 *       vaga (cancelamento ou aumento de vagas), os primeiros da fila são confirmados
 *       automaticamente, por ordem de chegada, e avisados por notificação e e-mail.</li>
 *   <li><b>Sessões concomitantes</b>: ninguém fica inscrito (nem na fila) em duas sessões que
 *       acontecem ao mesmo tempo. A linha da pessoa é travada durante a checagem, então dois
 *       pedidos simultâneos dela não passam juntos.</li>
 *   <li><b>Prazo</b>: inscrever e cancelar só até a sessão começar.</li>
 *   <li><b>Extra</b>: depois que a sessão começa, o assistente pode registrar quem chegar na
 *       porta — mas só se ainda houver vaga; se não houver, "sala lotada". A pessoa precisa ter
 *       conta, e a presença dela já fica registrada.</li>
 *   <li><b>Presença</b>: inscrição com presença registrada não pode mais ser cancelada
 *       (ver PresencaService).</li>
 * </ul>
 */
@Service
public class InscricaoService {

    static final Set<StatusInscricao> ATIVAS = EnumSet.of(StatusInscricao.CONFIRMADA, StatusInscricao.EM_ESPERA);

    private final InscricaoRepository inscricaoRepository;
    private final SessaoRepository sessaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public InscricaoService(InscricaoRepository inscricaoRepository, SessaoRepository sessaoRepository,
                            UsuarioRepository usuarioRepository, NotificacaoService notificacaoService,
                            Clock clock) {
        this.inscricaoRepository = inscricaoRepository;
        this.sessaoRepository = sessaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------
    // Participante
    // ------------------------------------------------------------------

    /** Confirma se houver vaga; senão, coloca no fim da fila de espera. */
    @Transactional
    public Inscricao inscrever(Long sessaoId, Long usuarioId) {
        // Ordem fixa das travas (pessoa, depois sessão) para não haver deadlock entre inscrições.
        Usuario usuario = usuarioRepository.findComBloqueioById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + usuarioId));
        Sessao sessao = travarSessao(sessaoId);
        LocalDateTime agora = LocalDateTime.now(clock);

        validarEventoAberto(sessao.getEvento(), agora);
        if (sessao.jaComecou(agora)) {
            throw new RegraDeNegocioException(
                    "As inscrições para " + Formatos.descricao(sessao) + " estão encerradas: a sessão já começou.");
        }

        inscricaoRepository.findFirstBySessaoIdAndUsuarioIdAndStatusIn(sessaoId, usuarioId, ATIVAS)
                .ifPresent(existente -> {
                    throw new RegraDeNegocioException(existente.getStatus() == StatusInscricao.CONFIRMADA
                            ? "Você já está inscrito(a) nesta sessão."
                            : "Você já está na fila de espera desta sessão.");
                });
        validarSemConflitoDeHorario(sessao, usuarioId);

        long confirmadas = inscricaoRepository.countBySessaoIdAndStatus(sessaoId, StatusInscricao.CONFIRMADA);
        Instant instante = clock.instant();
        Inscricao nova = confirmadas < sessao.getVagas()
                ? Inscricao.confirmada(sessao, usuario, instante)
                : Inscricao.naFilaDeEspera(sessao, usuario, instante);
        return inscricaoRepository.save(nova);
    }

    /** O participante só cancela a própria inscrição, e só até a sessão começar. */
    @Transactional
    public void cancelarPeloParticipante(Long inscricaoId, Long usuarioId) {
        Inscricao inscricao = carregarComSessaoTravada(inscricaoId);
        if (!inscricao.pertenceA(usuarioId)) {
            throw new AcessoNegadoException("Você só pode cancelar as suas próprias inscrições.");
        }
        LocalDateTime agora = LocalDateTime.now(clock);
        if (inscricao.getSessao().jaComecou(agora)) {
            throw new RegraDeNegocioException("Não é possível cancelar: a sessão já começou.");
        }
        cancelarELiberarVaga(inscricao);
    }

    // ------------------------------------------------------------------
    // Organizador
    // ------------------------------------------------------------------

    /** O organizador pode cancelar a inscrição de qualquer pessoa, a qualquer momento; a pessoa é avisada. */
    @Transactional
    public void cancelarPelaOrganizacao(Long inscricaoId) {
        Inscricao inscricao = carregarComSessaoTravada(inscricaoId);
        cancelarELiberarVaga(inscricao);
        String titulo = "Sua inscrição foi cancelada pela organização";
        String mensagem = "Sua inscrição em " + Formatos.descricao(inscricao.getSessao())
                + " foi cancelada pela organização do evento.";
        if (inscricao.getUsuario() != null) {
            notificacaoService.notificar(inscricao.getUsuario(), titulo, mensagem);
        } else {
            // Extra sem conta (registrado na porta): só tem e-mail.
            notificacaoService.enviarSomenteEmail(inscricao.getEmailExterno(), inscricao.getNomeExterno(), titulo, mensagem);
        }
    }

    /**
     * Evento cancelado: cancela todas as inscrições ativas das sessões dele e avisa cada pessoa
     * com o motivo informado pelo organizador. Chamado por EventoService, na mesma transação.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int cancelarTodasDoEvento(Evento evento, String motivo) {
        // Trava as sessões do evento: quem estiver se inscrevendo neste exato momento espera
        // o cancelamento terminar e então recebe "evento cancelado", em vez de ficar inscrito.
        for (Sessao sessao : sessaoRepository.findByEventoId(evento.getId())) {
            travarSessao(sessao.getId());
        }
        Instant instante = clock.instant();
        List<Inscricao> ativas = inscricaoRepository.findBySessaoEventoIdAndStatusIn(evento.getId(), ATIVAS);
        for (Inscricao inscricao : ativas) {
            inscricao.cancelar(instante);
            String mensagem = "O evento \"" + evento.getTitulo() + "\" foi cancelado pela organização. "
                    + "Sua inscrição em " + Formatos.descricao(inscricao.getSessao()) + " foi cancelada.\n"
                    + "Motivo: " + motivo;
            if (inscricao.getUsuario() != null) {
                notificacaoService.notificar(inscricao.getUsuario(), "Evento cancelado: " + evento.getTitulo(), mensagem);
            } else {
                notificacaoService.enviarSomenteEmail(inscricao.getEmailExterno(), inscricao.getNomeExterno(),
                        "Evento cancelado: " + evento.getTitulo(), mensagem);
            }
        }
        return ativas.size();
    }

    /**
     * Exclusão de conta: apaga todas as inscrições da pessoa. Onde ela ocupava uma vaga confirmada
     * de sessão que ainda não começou, a fila anda (os promovidos são avisados).
     * Quem chama já conferiu que não há presença registrada e trava a linha do usuário antes.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void removerInscricoesDoUsuario(Long usuarioId) {
        for (Inscricao inscricao : inscricaoRepository.findByUsuarioIdOrderByCriadaEmDesc(usuarioId)) {
            if (inscricao.temPresenca()) {
                throw new IllegalStateException("Inscrição com presença registrada não pode ser apagada.");
            }
            Sessao sessao = travarSessao(inscricao.getSessao().getId());
            boolean ocupavaVaga = inscricao.getStatus() == StatusInscricao.CONFIRMADA;
            inscricaoRepository.delete(inscricao);
            inscricaoRepository.flush();
            if (ocupavaVaga) {
                promoverFila(sessao);
            }
        }
    }

    // ------------------------------------------------------------------
    // Assistente (porta do evento)
    // ------------------------------------------------------------------

    /**
     * Registra alguém que chegou na porta. Só vale com a sessão em andamento e com vaga sobrando
     * (por exemplo, de quem cancelou ou de vagas que não foram preenchidas). Sem vaga: sala lotada.
     * A pessoa precisa ter conta no sistema, e a presença dela já fica registrada.
     *
     * @param email e-mail da conta da pessoa
     */
    @Transactional
    public Inscricao registrarExtra(Long sessaoId, String email, Long assistenteId) {
        Sessao sessao = travarSessao(sessaoId);
        Usuario assistente = usuarioRepository.findById(assistenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + assistenteId));
        LocalDateTime agora = LocalDateTime.now(clock);

        if (sessao.getEvento().isCancelado()) {
            throw new RegraDeNegocioException("O evento desta sessão foi cancelado.");
        }
        if (!sessao.jaComecou(agora)) {
            throw new RegraDeNegocioException("O registro de extras abre quando a sessão começar ("
                    + Formatos.inicio(sessao) + "). Até lá, a inscrição é feita pelo próprio participante.");
        }
        if (sessao.jaTerminou(agora)) {
            throw new RegraDeNegocioException("Esta sessão já terminou.");
        }

        long confirmadas = inscricaoRepository.countBySessaoIdAndStatus(sessaoId, StatusInscricao.CONFIRMADA);
        if (confirmadas >= sessao.getVagas()) {
            throw new RegraDeNegocioException(
                    "Sala lotada: as " + sessao.getVagas() + " vagas desta sessão estão ocupadas.");
        }

        String emailNormalizado = Usuario.normalizarEmail(email);
        if (!StringUtils.hasText(emailNormalizado)) {
            throw new IllegalArgumentException("Informe o e-mail da pessoa.");
        }
        Usuario participante = usuarioRepository.findByEmailIgnoreCase(emailNormalizado)
                .orElseThrow(() -> new RegraDeNegocioException(
                        "Não há conta com o e-mail " + emailNormalizado + ". Para participar, a pessoa precisa "
                                + "se cadastrar no sistema antes."));
        Instant instante = clock.instant();

        Optional<Inscricao> ativa = inscricaoRepository
                .findFirstBySessaoIdAndUsuarioIdAndStatusIn(sessaoId, participante.getId(), ATIVAS);
        if (ativa.isPresent()) {
            Inscricao existente = ativa.get();
            if (existente.getStatus() == StatusInscricao.CONFIRMADA) {
                throw new RegraDeNegocioException(participante.getNome() + " já está inscrito(a) nesta sessão. "
                        + "Registre a presença pelo QR Code ou pela lista de chamada.");
            }
            // Estava na fila e chegou na porta com vaga sobrando: confirma como extra (e presente).
            existente.confirmarComoExtra(assistente, instante);
            return existente;
        }
        return inscricaoRepository.save(Inscricao.extraDeUsuario(sessao, participante, assistente, instante));
    }

    // ------------------------------------------------------------------
    // Fila de espera
    // ------------------------------------------------------------------

    /**
     * Confirma os primeiros da fila enquanto houver vaga (RN05) e avisa cada um.
     * Exige que a sessão já esteja travada pela transação atual (quem chama faz isso).
     *
     * Depois que a sessão começa, a fila não anda mais: a vaga que sobrar fica para o
     * assistente registrar quem estiver na porta.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Inscricao> promoverFila(Sessao sessao) {
        if (sessao.jaComecou(LocalDateTime.now(clock))) {
            return List.of();
        }
        long confirmadas = inscricaoRepository.countBySessaoIdAndStatus(sessao.getId(), StatusInscricao.CONFIRMADA);
        long vagasLivres = sessao.getVagas() - confirmadas;
        if (vagasLivres <= 0) {
            return List.of();
        }

        List<Inscricao> fila = inscricaoRepository
                .findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(sessao.getId(), StatusInscricao.EM_ESPERA);
        List<Inscricao> promovidas = new ArrayList<>();
        Instant instante = clock.instant();
        for (Inscricao inscricao : fila) {
            if (promovidas.size() >= vagasLivres) {
                break;
            }
            inscricao.confirmar(instante);
            promovidas.add(inscricao);
            notificacaoService.notificar(inscricao.getUsuario(),
                    "Você conseguiu uma vaga!",
                    "Abriu uma vaga em " + Formatos.descricao(sessao)
                            + " e sua inscrição saiu da fila de espera: agora ela está CONFIRMADA.\n"
                            + "Se não puder ir, cancele em \"Minhas inscrições\" para liberar a vaga para outra pessoa.");
        }
        return promovidas;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public long contarConfirmadas(Long sessaoId) {
        return inscricaoRepository.countBySessaoIdAndStatus(sessaoId, StatusInscricao.CONFIRMADA);
    }

    @Transactional(readOnly = true)
    public boolean temInscricoesAtivas(Long sessaoId) {
        return inscricaoRepository.existsBySessaoIdAndStatusIn(sessaoId, ATIVAS);
    }

    /** Posição na fila (1 = próxima a ser chamada), ou null se não estiver na fila. */
    @Transactional(readOnly = true)
    public Integer posicaoNaFila(Inscricao inscricao) {
        if (inscricao.getStatus() != StatusInscricao.EM_ESPERA) {
            return null;
        }
        long naFrente = inscricaoRepository.contarNaFrente(inscricao.getSessao().getId(), StatusInscricao.EM_ESPERA,
                inscricao.getCriadaEm(), inscricao.getId());
        return (int) naFrente + 1;
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarDoUsuario(Long usuarioId) {
        return inscricaoRepository.findByUsuarioIdOrderByCriadaEmDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarDaSessao(Long sessaoId) {
        if (!sessaoRepository.existsById(sessaoId)) {
            throw new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId);
        }
        return inscricaoRepository.findBySessaoIdOrderByCriadaEmAscIdAsc(sessaoId);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarDoEvento(Long eventoId) {
        return inscricaoRepository.findBySessaoEventoIdOrderByCriadaEmAscIdAsc(eventoId);
    }

    /** Inscrições ativas do usuário nas sessões informadas, por id da sessão (para o catálogo). */
    @Transactional(readOnly = true)
    public Map<Long, Inscricao> ativasDoUsuarioPorSessao(Long usuarioId, Collection<Long> sessaoIds) {
        Map<Long, Inscricao> resultado = new HashMap<>();
        if (sessaoIds.isEmpty()) {
            return resultado;
        }
        for (Inscricao inscricao : inscricaoRepository.findByUsuarioIdAndSessaoIdInAndStatusIn(usuarioId, sessaoIds, ATIVAS)) {
            resultado.put(inscricao.getSessao().getId(), inscricao);
        }
        return resultado;
    }

    /** Ocupação de várias sessões de uma vez (uma consulta só), para o catálogo e o dashboard. */
    @Transactional(readOnly = true)
    public Map<Long, OcupacaoSessao> ocupacaoPorSessao(Collection<Long> sessaoIds) {
        Map<Long, long[]> contagens = new HashMap<>();
        if (!sessaoIds.isEmpty()) {
            for (Object[] linha : inscricaoRepository.contarPorSessao(sessaoIds)) {
                Long sessaoId = (Long) linha[0];
                StatusInscricao status = (StatusInscricao) linha[1];
                boolean extra = (Boolean) linha[2];
                long quantidade = ((Number) linha[3]).longValue();

                // [0]=confirmadas, [1]=extras, [2]=em espera, [3]=canceladas
                long[] c = contagens.computeIfAbsent(sessaoId, id -> new long[4]);
                switch (status) {
                    case CONFIRMADA -> {
                        c[0] += quantidade;
                        if (extra) {
                            c[1] += quantidade;
                        }
                    }
                    case EM_ESPERA -> c[2] += quantidade;
                    case CANCELADA -> c[3] += quantidade;
                }
            }
        }
        Map<Long, Long> presentes = new HashMap<>();
        if (!sessaoIds.isEmpty()) {
            for (Object[] linha : inscricaoRepository.contarPresentesPorSessao(sessaoIds)) {
                presentes.put((Long) linha[0], ((Number) linha[1]).longValue());
            }
        }
        Map<Long, OcupacaoSessao> resultado = new HashMap<>();
        for (Long sessaoId : sessaoIds) {
            long[] c = contagens.get(sessaoId);
            resultado.put(sessaoId, c == null ? OcupacaoSessao.VAZIA
                    : new OcupacaoSessao(c[0], c[1], c[2], c[3], presentes.getOrDefault(sessaoId, 0L)));
        }
        return resultado;
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Sessao travarSessao(Long sessaoId) {
        return sessaoRepository.findComBloqueioById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId));
    }

    /**
     * Trava a sessão ANTES de carregar a inscrição. Se carregássemos a inscrição primeiro,
     * poderíamos estar olhando um retrato desatualizado (ex.: outra requisição acabou de
     * promovê-la ou cancelá-la).
     */
    private Inscricao carregarComSessaoTravada(Long inscricaoId) {
        Long sessaoId = inscricaoRepository.findSessaoIdDaInscricao(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada: " + inscricaoId));
        travarSessao(sessaoId);
        return inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada: " + inscricaoId));
    }

    private void cancelarELiberarVaga(Inscricao inscricao) {
        if (!inscricao.isAtiva()) {
            throw new RegraDeNegocioException("Esta inscrição já está cancelada.");
        }
        if (inscricao.temPresenca()) {
            throw new RegraDeNegocioException("Esta inscrição já tem presença registrada e não pode ser cancelada. "
                    + "Se a presença foi marcada por engano, o organizador pode removê-la antes.");
        }
        boolean ocupavaVaga = inscricao.getStatus() == StatusInscricao.CONFIRMADA;
        inscricao.cancelar(clock.instant());
        if (ocupavaVaga) {
            promoverFila(inscricao.getSessao());
        }
    }

    /**
     * Sessões concomitantes: a pessoa não pode estar em duas sessões que acontecem ao mesmo
     * tempo. Vale para inscrição confirmada e para fila de espera (quem está na fila pode ser
     * promovido a qualquer momento e acabaria com duas vagas no mesmo horário).
     */
    private void validarSemConflitoDeHorario(Sessao nova, Long usuarioId) {
        for (Inscricao ativa : inscricaoRepository.findByUsuarioIdAndStatusIn(usuarioId, ATIVAS)) {
            Sessao outra = ativa.getSessao();
            if (!outra.getId().equals(nova.getId()) && outra.sobrepoeCom(nova)) {
                String situacao = ativa.getStatus() == StatusInscricao.CONFIRMADA
                        ? "Você já está inscrito(a) em "
                        : "Você está na fila de espera de ";
                throw new RegraDeNegocioException(situacao + Formatos.descricao(outra)
                        + ", que acontece no mesmo horário desta sessão. Cancele aquela inscrição em"
                        + " \"Minhas inscrições\" se preferir esta.");
            }
        }
    }

    private void validarEventoAberto(Evento evento, LocalDateTime agora) {
        if (!evento.aceitaInscricoes(agora.toLocalDate())) {
            throw new RegraDeNegocioException(evento.isCancelado()
                    ? "O evento \"" + evento.getTitulo() + "\" foi cancelado."
                    : "O evento \"" + evento.getTitulo() + "\" já foi encerrado.");
        }
    }
}
