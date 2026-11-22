package br.edu.mackenzie.auditoriointeligente.registration.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Regras de presença. A sessão de teste é em 10/11/2026, das 14:00 às 16:00 (horário de São Paulo);
 * o registro abre 30 minutos antes e a lista de chamada aceita até 24 horas depois do fim.
 */
class PresencaServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final Long SESSAO_ID = 10L;
    private static final Long INSCRICAO_ID = 100L;

    private InscricaoRepository inscricaoRepository;
    private SessaoRepository sessaoRepository;
    private UsuarioRepository usuarioRepository;
    private CertificadoRepository certificadoRepository;

    private Evento evento;
    private Sessao sessao;
    private Usuario aluno;
    private Usuario assistente;
    private Inscricao inscricao;

    @BeforeEach
    void setUp() {
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        sessaoRepository = Mockito.mock(SessaoRepository.class);
        usuarioRepository = Mockito.mock(UsuarioRepository.class);
        certificadoRepository = Mockito.mock(CertificadoRepository.class);

        evento = new Evento("Semana da FCI", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12));
        definirId(evento, 1L);
        sessao = new Sessao(evento, "Palestra de abertura", TipoSessao.PALESTRA,
                LocalDate.of(2026, 11, 10), LocalTime.of(14, 0),
                LocalDate.of(2026, 11, 10), LocalTime.of(16, 0),
                new Espaco("Auditório Ruy Barbosa", TipoEspaco.FISICO), 50);
        definirId(sessao, SESSAO_ID);

        aluno = usuario(1L, "Ana", "ana@aluno.com", PapelUsuario.PARTICIPANTE);
        assistente = usuario(3L, "Carla", "carla@monitor.com", PapelUsuario.ASSISTENTE);

        inscricao = Inscricao.confirmada(sessao, aluno, momento(10, 9, 0));
        definirId(inscricao, INSCRICAO_ID);

        when(sessaoRepository.findComBloqueioById(SESSAO_ID)).thenReturn(Optional.of(sessao));
        when(sessaoRepository.existsById(SESSAO_ID)).thenReturn(true);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(assistente));
        when(inscricaoRepository.findSessaoIdDaInscricao(INSCRICAO_ID)).thenReturn(Optional.of(SESSAO_ID));
        when(inscricaoRepository.findById(INSCRICAO_ID)).thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findSessaoIdPorCodigoCheckin(inscricao.getCodigoCheckin()))
                .thenReturn(Optional.of(SESSAO_ID));
        when(inscricaoRepository.findByCodigoCheckin(inscricao.getCodigoCheckin())).thenReturn(Optional.of(inscricao));
    }

    // ------------------------------------------------------------------
    // QR Code
    // ------------------------------------------------------------------

    @Test
    void qrCodeRegistraPresencaAPartirDe30MinutosAntesDoInicio() {
        Inscricao resultado = servicoEm(10, 13, 30).registrarPorQrCode(codigo(), 3L);

        assertThat(resultado.temPresenca()).isTrue();
        assertThat(resultado.getPresenteEm()).isEqualTo(momento(10, 13, 30));
        assertThat(resultado.getPresencaRegistradaPor()).isSameAs(assistente);
    }

    @Test
    void qrCodeAntesDaJanelaEhRecusado() {
        assertThatThrownBy(() -> servicoEm(10, 13, 29).registrarPorQrCode(codigo(), 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("abre em 10/11/2026 às 13:30");
        assertThat(inscricao.temPresenca()).isFalse();
    }

    @Test
    void qrCodeDepoisDoFimEhRecusadoMasAListaDeChamadaAindaAceita() {
        assertThatThrownBy(() -> servicoEm(10, 16, 1).registrarPorQrCode(codigo(), 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("lista de chamada");

        Inscricao resultado = servicoEm(10, 16, 1).registrarPorChamada(INSCRICAO_ID, 3L);
        assertThat(resultado.temPresenca()).isTrue();
    }

    @Test
    void listaDeChamadaFechaVinteEQuatroHorasDepoisDoFim() {
        assertThatThrownBy(() -> servicoEm(11, 16, 1).registrarPorChamada(INSCRICAO_ID, 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("terminou em 11/11/2026 às 16:00");
    }

    @Test
    void presencaDuplicadaEhRecusada() {
        servicoEm(10, 14, 0).registrarPorQrCode(codigo(), 3L);

        assertThatThrownBy(() -> servicoEm(10, 14, 5).registrarPorQrCode(codigo(), 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("já foi registrada em 10/11/2026 às 14:00");
    }

    @Test
    void quemEstaNaFilaDeEsperaNaoRecebePresenca() {
        Inscricao naFila = Inscricao.naFilaDeEspera(sessao, aluno, momento(10, 9, 0));
        when(inscricaoRepository.findSessaoIdPorCodigoCheckin(naFila.getCodigoCheckin())).thenReturn(Optional.of(SESSAO_ID));
        when(inscricaoRepository.findByCodigoCheckin(naFila.getCodigoCheckin())).thenReturn(Optional.of(naFila));

        assertThatThrownBy(() -> servicoEm(10, 14, 0).registrarPorQrCode(naFila.getCodigoCheckin().toString(), 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("fila de espera");
    }

    @Test
    void inscricaoCanceladaNaoRecebePresenca() {
        inscricao.cancelar(momento(10, 10, 0));

        assertThatThrownBy(() -> servicoEm(10, 14, 0).registrarPorChamada(INSCRICAO_ID, 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("foi cancelada");
    }

    @Test
    void qrCodeQueNaoEhDoSistemaEhRecusado() {
        assertThatThrownBy(() -> servicoEm(10, 14, 0).registrarPorQrCode("https://exemplo.com", 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("QR Code inválido");
    }

    @Test
    void qrCodeDeOutraInscricaoInexistenteEhRecusado() {
        when(inscricaoRepository.findSessaoIdPorCodigoCheckin(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicoEm(10, 14, 0).registrarPorQrCode(UUID.randomUUID().toString(), 3L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("não corresponde a nenhuma inscrição");
    }

    // ------------------------------------------------------------------
    // Remoção (organizador)
    // ------------------------------------------------------------------

    @Test
    void organizadorRemovePresencaEnquantoNaoHaCertificado() {
        inscricao.registrarPresenca(assistente, momento(10, 14, 0));

        servicoEm(10, 17, 0).removerPresenca(INSCRICAO_ID);

        assertThat(inscricao.temPresenca()).isFalse();
        assertThat(inscricao.getPresencaRegistradaPor()).isNull();
    }

    @Test
    void naoRemovePresencaSeOCertificadoDaSessaoJaFoiEmitido() {
        inscricao.registrarPresenca(assistente, momento(10, 14, 0));
        when(certificadoRepository.existsByInscricaoIdAndRevogadoEmIsNull(INSCRICAO_ID)).thenReturn(true);

        assertThatThrownBy(() -> servicoEm(10, 18, 0).removerPresenca(INSCRICAO_ID))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Revogue o certificado");
        assertThat(inscricao.temPresenca()).isTrue();
    }

    @Test
    void naoRemovePresencaSeOCertificadoDoEventoJaFoiEmitido() {
        inscricao.registrarPresenca(assistente, momento(10, 14, 0));
        when(certificadoRepository.existsByTipoAndEventoIdAndUsuarioIdAndRevogadoEmIsNull(
                eq(TipoCertificado.EVENTO), eq(1L), eq(1L))).thenReturn(true);

        assertThatThrownBy(() -> servicoEm(10, 18, 0).removerPresenca(INSCRICAO_ID))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("certificado do evento");
    }

    // ------------------------------------------------------------------
    // QR Code do aluno
    // ------------------------------------------------------------------

    @Test
    void alunoVeOProprioCodigoDeCheckin() {
        assertThat(servicoEm(10, 9, 0).inscricaoParaCheckin(INSCRICAO_ID, 1L)).isSameAs(inscricao);
    }

    @Test
    void ninguemVeOCodigoDeCheckinDeOutraPessoa() {
        assertThatThrownBy(() -> servicoEm(10, 9, 0).inscricaoParaCheckin(INSCRICAO_ID, 2L))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void listaDeChamadaVemEmOrdemAlfabetica() {
        Usuario bruno = usuario(2L, "bruno", "bruno@aluno.com", PapelUsuario.PARTICIPANTE);
        Inscricao doBruno = Inscricao.confirmada(sessao, bruno, momento(10, 8, 0));
        when(inscricaoRepository.findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(eq(SESSAO_ID), any()))
                .thenReturn(List.of(doBruno, inscricao));

        assertThat(servicoEm(10, 14, 0).listaDeChamada(SESSAO_ID))
                .extracting(Inscricao::getNomeParticipante)
                .containsExactly("Ana", "bruno");
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private PresencaService servicoEm(int dia, int hora, int minuto) {
        Clock clock = Clock.fixed(momento(dia, hora, minuto), SAO_PAULO);
        return new PresencaService(inscricaoRepository, sessaoRepository, usuarioRepository, certificadoRepository,
                clock, 30, 24);
    }

    private String codigo() {
        return inscricao.getCodigoCheckin().toString();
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
