package br.edu.mackenzie.auditoriointeligente.certificate.services;

import br.edu.mackenzie.auditoriointeligente.certificate.dtos.EmissaoCertificadosResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EventoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.notification.services.NotificacaoService;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras de emissão. Evento de teste com duas sessões:
 * <ul>
 *   <li>sessão 1: 10/11/2026, 14:00–16:00 (2 h)</li>
 *   <li>sessão 2: 11/11/2026, 09:00–10:30 (1 h 30)</li>
 * </ul>
 */
class CertificadoServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private CertificadoRepository certificadoRepository;
    private InscricaoRepository inscricaoRepository;
    private SessaoRepository sessaoRepository;
    private EventoRepository eventoRepository;
    private UsuarioRepository usuarioRepository;
    private NotificacaoService notificacaoService;

    private Evento evento;
    private Sessao sessao1;
    private Sessao sessao2;
    private Usuario aluno;
    private Usuario assistente;
    private Inscricao naSessao1;
    private Inscricao naSessao2;

    @BeforeEach
    void setUp() {
        certificadoRepository = Mockito.mock(CertificadoRepository.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        sessaoRepository = Mockito.mock(SessaoRepository.class);
        eventoRepository = Mockito.mock(EventoRepository.class);
        usuarioRepository = Mockito.mock(UsuarioRepository.class);
        notificacaoService = Mockito.mock(NotificacaoService.class);

        evento = new Evento("Semana da FCI", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12));
        definirId(evento, 1L);
        sessao1 = sessao(10L, "Palestra de abertura", 10, LocalTime.of(14, 0), LocalTime.of(16, 0));
        sessao2 = sessao(11L, "Oficina de Spring", 11, LocalTime.of(9, 0), LocalTime.of(10, 30));

        aluno = usuario(1L, "Ana Souza", "ana@aluno.com", PapelUsuario.PARTICIPANTE);
        assistente = usuario(3L, "Carla", "carla@monitor.com", PapelUsuario.ASSISTENTE);

        naSessao1 = presente(100L, sessao1, momento(10, 14, 0));
        naSessao2 = presente(101L, sessao2, momento(11, 9, 0));

        when(inscricaoRepository.findById(100L)).thenReturn(Optional.of(naSessao1));
        when(inscricaoRepository.findById(101L)).thenReturn(Optional.of(naSessao2));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));
        when(sessaoRepository.findByEventoId(1L)).thenReturn(List.of(sessao1, sessao2));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(
                usuario(9L, "Organizador", "org@fci.com", PapelUsuario.ORGANIZADOR)));
        when(certificadoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------------
    // Certificado da sessão
    // ------------------------------------------------------------------

    @Test
    void certificadoDaSessaoSaiUmaHoraDepoisDoFim() {
        CertificadoService servico = servicoEm(10, 17, 0);

        assertThat(servico.emitirDaSessao(100L, LocalDateTime.of(2026, 11, 10, 15, 59))).isFalse();
        assertThat(servico.emitirDaSessao(100L, LocalDateTime.of(2026, 11, 10, 16, 0))).isTrue();

        Certificado certificado = certificadoSalvo();
        assertThat(certificado.getTipo()).isEqualTo(TipoCertificado.SESSAO);
        assertThat(certificado.getNomeParticipante()).isEqualTo("Ana Souza");
        assertThat(certificado.getTituloSessao()).isEqualTo("Palestra de abertura");
        assertThat(certificado.getTituloEvento()).isEqualTo("Semana da FCI");
        assertThat(certificado.getCargaHorariaMinutos()).isEqualTo(120);
        assertThat(certificado.getCodigo()).matches("[2-9A-Z]{4}-[2-9A-Z]{4}-[2-9A-Z]{4}");
        verify(notificacaoService).notificar(eq(aluno), eq("Certificado disponível"), contains("Palestra de abertura"));
    }

    @Test
    void semPresencaNaoHaCertificado() {
        Inscricao semPresenca = Inscricao.confirmada(sessao1, aluno, momento(9, 10, 0));
        definirId(semPresenca, 102L);
        when(inscricaoRepository.findById(102L)).thenReturn(Optional.of(semPresenca));

        assertThat(servicoEm(10, 17, 0).emitirDaSessao(102L, LocalDateTime.of(2026, 11, 10, 16, 0))).isFalse();
        verify(certificadoRepository, never()).save(any());
    }

    @Test
    void eventoCanceladoNaoGeraCertificado() {
        evento.cancelar("Motivo de teste", momento(10, 20, 0));

        assertThat(servicoEm(10, 22, 0).emitirDaSessao(100L, LocalDateTime.of(2026, 11, 10, 21, 0))).isFalse();
        verify(certificadoRepository, never()).save(any());
    }

    @Test
    void naoEmiteDuasVezesParaAMesmaInscricao() {
        when(certificadoRepository.existsByInscricaoId(100L)).thenReturn(true);

        assertThat(servicoEm(10, 17, 0).emitirDaSessao(100L, LocalDateTime.of(2026, 11, 10, 16, 0))).isFalse();
        verify(certificadoRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // Certificado do evento
    // ------------------------------------------------------------------

    @Test
    void quemAssistiuTodasAsSessoesRecebeOCertificadoDoEvento() {
        when(inscricaoRepository.findComPresencaDoUsuarioNoEvento(eq(1L), eq(1L), any()))
                .thenReturn(List.of(naSessao1, naSessao2));

        assertThat(servicoEm(11, 11, 30).emitirDoEvento(1L, 1L, LocalDateTime.of(2026, 11, 11, 10, 30))).isTrue();

        Certificado certificado = certificadoSalvo();
        assertThat(certificado.getTipo()).isEqualTo(TipoCertificado.EVENTO);
        assertThat(certificado.getCargaHorariaMinutos()).isEqualTo(120 + 90);
        assertThat(certificado.getDataInicio()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(certificado.getDataFim()).isEqualTo(LocalDate.of(2026, 11, 11));
        assertThat(certificado.getSessao()).isNull();
        assertThat(certificado.getInscricao()).isNull();
    }

    @Test
    void faltouEmUmaSessaoNaoRecebeOCertificadoDoEvento() {
        when(inscricaoRepository.findComPresencaDoUsuarioNoEvento(eq(1L), eq(1L), any()))
                .thenReturn(List.of(naSessao1));

        assertThat(servicoEm(11, 11, 30).emitirDoEvento(1L, 1L, LocalDateTime.of(2026, 11, 11, 10, 30))).isFalse();
        verify(certificadoRepository, never()).save(any());
    }

    @Test
    void certificadoDoEventoEsperaAUltimaSessaoTerminar() {
        when(inscricaoRepository.findComPresencaDoUsuarioNoEvento(eq(1L), eq(1L), any()))
                .thenReturn(List.of(naSessao1, naSessao2));

        assertThat(servicoEm(11, 11, 0).emitirDoEvento(1L, 1L, LocalDateTime.of(2026, 11, 11, 10, 0))).isFalse();
    }

    @Test
    void eventoComUmaSessaoSoNaoTemCertificadoDeEvento() {
        when(sessaoRepository.findByEventoId(1L)).thenReturn(List.of(sessao1));
        when(inscricaoRepository.findComPresencaDoUsuarioNoEvento(eq(1L), eq(1L), any()))
                .thenReturn(List.of(naSessao1));

        assertThat(servicoEm(11, 11, 30).emitirDoEvento(1L, 1L, LocalDateTime.of(2026, 11, 11, 10, 30))).isFalse();
    }

    // ------------------------------------------------------------------
    // Rodada de emissão
    // ------------------------------------------------------------------

    @Test
    void rodadaDeEmissaoUsaOPrazoDeUmaHoraEContaOQueEmitiu() {
        when(certificadoRepository.inscricoesAguardandoCertificado(any())).thenReturn(List.of(100L, 101L));
        when(certificadoRepository.participantesAguardandoCertificadoDeEvento(any(), anyInt()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 1L}));
        when(inscricaoRepository.findComPresencaDoUsuarioNoEvento(eq(1L), eq(1L), any()))
                .thenReturn(List.of(naSessao1, naSessao2));

        EmissaoCertificadosResponse resultado = servicoEm(11, 11, 30).emitirPendentes();

        assertThat(resultado).isEqualTo(new EmissaoCertificadosResponse(2, 1, 0));
        verify(certificadoRepository).inscricoesAguardandoCertificado(LocalDateTime.of(2026, 11, 11, 10, 30));
        verify(certificadoRepository).participantesAguardandoCertificadoDeEvento(
                LocalDateTime.of(2026, 11, 11, 10, 30), 2);
    }

    @Test
    void falhaEmUmCertificadoNaoImpedeOsOutros() {
        when(certificadoRepository.inscricoesAguardandoCertificado(any())).thenReturn(List.of(100L, 101L));
        when(certificadoRepository.existsByInscricaoId(100L)).thenThrow(new IllegalStateException("banco fora do ar"));

        EmissaoCertificadosResponse resultado = servicoEm(11, 11, 30).emitirPendentes();

        assertThat(resultado.certificadosDeSessao()).isEqualTo(1);
        assertThat(resultado.falhas()).isEqualTo(1);
    }

    // ------------------------------------------------------------------
    // Download e revogação
    // ------------------------------------------------------------------

    @Test
    void soODonoOuOOrganizadorBaixamOPdf() {
        Certificado certificado = certificadoPersistido();
        CertificadoService servico = servicoEm(11, 12, 0);

        assertThat(servico.buscarParaDownload(500L, 1L, false)).isSameAs(certificado);
        assertThat(servico.buscarParaDownload(500L, 9L, true)).isSameAs(certificado);
        assertThatThrownBy(() -> servico.buscarParaDownload(500L, 2L, false))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void certificadoRevogadoNaoPodeSerBaixadoEApareceComoInvalidoNaVerificacao() {
        Certificado certificado = certificadoPersistido();
        when(certificadoRepository.findByCodigo(certificado.getCodigo())).thenReturn(Optional.of(certificado));
        CertificadoService servico = servicoEm(11, 12, 0);

        servico.revogar(500L, "Presença registrada por engano", 9L);

        assertThat(certificado.isRevogado()).isTrue();
        assertThatThrownBy(() -> servico.buscarParaDownload(500L, 1L, false))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("revogado");
        assertThat(servico.verificar(" " + certificado.getCodigo().toLowerCase() + " ").isRevogado()).isTrue();
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private CertificadoService servicoEm(int dia, int hora, int minuto) {
        Clock clock = Clock.fixed(momento(dia, hora, minuto), SAO_PAULO);
        return new CertificadoService(certificadoRepository, inscricaoRepository, sessaoRepository, eventoRepository,
                usuarioRepository, notificacaoService, new GeradorCodigoCertificado(),
                Mockito.mock(GeradorPdfCertificado.class), TransactionOperations.withoutTransaction(), clock, 60, 2);
    }

    private Certificado certificadoSalvo() {
        ArgumentCaptor<Certificado> captor = ArgumentCaptor.forClass(Certificado.class);
        verify(certificadoRepository).save(captor.capture());
        return captor.getValue();
    }

    private Certificado certificadoPersistido() {
        Certificado certificado = Certificado.daSessao(naSessao1, "ABCD-EFGH-JKMN", momento(10, 17, 0));
        definirId(certificado, 500L);
        when(certificadoRepository.findById(500L)).thenReturn(Optional.of(certificado));
        return certificado;
    }

    private Sessao sessao(Long id, String titulo, int dia, LocalTime inicio, LocalTime fim) {
        LocalDate data = LocalDate.of(2026, 11, dia);
        Sessao sessao = new Sessao(evento, titulo, TipoSessao.PALESTRA, data, inicio, data, fim,
                new Espaco("Auditório", TipoEspaco.FISICO), 50);
        definirId(sessao, id);
        return sessao;
    }

    private Inscricao presente(Long id, Sessao sessao, Instant presenteEm) {
        Inscricao inscricao = Inscricao.confirmada(sessao, aluno, momento(9, 10, 0));
        inscricao.registrarPresenca(assistente, presenteEm);
        definirId(inscricao, id);
        return inscricao;
    }

    private static Instant momento(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 11, dia, hora, minuto).atZone(SAO_PAULO).toInstant();
    }

    private static Usuario usuario(Long id, String nome, String email, PapelUsuario papel) {
        Usuario usuario = new Usuario(nome, email, papel);
        definirId(usuario, id);
        return usuario;
    }

    private static void definirId(Object entidade, Long id) {
        try {
            var campo = entidade.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidade, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
