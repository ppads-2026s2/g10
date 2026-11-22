package br.edu.mackenzie.auditoriointeligente.material.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.material.entities.Material;
import br.edu.mackenzie.auditoriointeligente.material.entities.MaterialConteudo;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialConteudoRepository;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialRepository;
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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialServiceTest {

    private static final Long SESSAO_ID = 10L;

    private MaterialRepository materialRepository;
    private MaterialConteudoRepository conteudoRepository;
    private SessaoRepository sessaoRepository;
    private UsuarioRepository usuarioRepository;
    private InscricaoRepository inscricaoRepository;
    private NotificacaoService notificacaoService;
    private MaterialService servico;

    private Sessao sessao;
    private Usuario organizador;
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        materialRepository = Mockito.mock(MaterialRepository.class);
        conteudoRepository = Mockito.mock(MaterialConteudoRepository.class);
        sessaoRepository = Mockito.mock(SessaoRepository.class);
        usuarioRepository = Mockito.mock(UsuarioRepository.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        notificacaoService = Mockito.mock(NotificacaoService.class);
        servico = new MaterialService(materialRepository, conteudoRepository, sessaoRepository, usuarioRepository,
                inscricaoRepository, notificacaoService, Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC")),
                1, "pdf,pptx");

        Evento evento = new Evento("Semana da FCI", LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7));
        sessao = new Sessao(evento, "Abertura", TipoSessao.PALESTRA, LocalDate.of(2026, 12, 7), LocalTime.of(9, 0),
                LocalDate.of(2026, 12, 7), LocalTime.of(10, 0), new Espaco("Auditório", TipoEspaco.FISICO), 50);
        definirId(sessao, SESSAO_ID);
        organizador = usuario(9L, "Org", PapelUsuario.ORGANIZADOR);
        aluno = usuario(1L, "Ana", PapelUsuario.PARTICIPANTE);

        when(sessaoRepository.findById(SESSAO_ID)).thenReturn(Optional.of(sessao));
        when(sessaoRepository.existsById(SESSAO_ID)).thenReturn(true);
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(organizador));
        when(materialRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inscricaoRepository.findFirstBySessaoIdAndUsuarioIdAndStatusIn(any(), any(), anyCollection()))
                .thenReturn(Optional.empty());
    }

    @Test
    void organizadorEnviaSlidesEOsConfirmadosSaoAvisados() {
        when(inscricaoRepository.findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(eq(SESSAO_ID), any()))
                .thenReturn(List.of(Inscricao.confirmada(sessao, aluno, Instant.now())));
        byte[] pdf = "%PDF-1.4 slides".getBytes();

        Material material = servico.enviar(SESSAO_ID, "  ", "C:\\Users\\x\\Slides Aula 1.PDF", "application/pdf", pdf, 9L);

        assertThat(material.getTitulo()).isEqualTo("Slides Aula 1");
        assertThat(material.getNomeArquivo()).isEqualTo("Slides Aula 1.PDF");
        assertThat(material.getTamanhoBytes()).isEqualTo(pdf.length);
        assertThat(material.getEnviadoPor()).isSameAs(organizador);
        ArgumentCaptor<MaterialConteudo> conteudo = ArgumentCaptor.forClass(MaterialConteudo.class);
        verify(conteudoRepository).save(conteudo.capture());
        assertThat(conteudo.getValue().getConteudo()).isEqualTo(pdf);
        verify(notificacaoService).notificar(eq(aluno), eq("Novo material: Abertura"), contains("Slides Aula 1"));
    }

    @Test
    void recusaExtensaoNaoAceita() {
        assertThatThrownBy(() -> servico.enviar(SESSAO_ID, null, "virus.exe", null, new byte[]{1}, 9L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("(.exe)")
                .hasMessageContaining("pdf, pptx");
        verify(materialRepository, never()).save(any());
    }

    @Test
    void recusaArquivoAcimaDoLimite() {
        byte[] grande = new byte[1024 * 1024 + 1];
        assertThatThrownBy(() -> servico.enviar(SESSAO_ID, "Slides", "aula.pdf", null, grande, 9L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("o limite é 1 MB");
    }

    @Test
    void recusaArquivoVazio() {
        assertThatThrownBy(() -> servico.enviar(SESSAO_ID, "Slides", "aula.pdf", null, new byte[0], 9L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void participanteSemInscricaoConfirmadaNaoVeOsMateriais() {
        assertThatThrownBy(() -> servico.listarDaSessao(SESSAO_ID, 1L, false))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void participanteConfirmadoEGestorVeemOsMateriais() {
        when(inscricaoRepository.findFirstBySessaoIdAndUsuarioIdAndStatusIn(eq(SESSAO_ID), eq(1L), anyCollection()))
                .thenReturn(Optional.of(Inscricao.confirmada(sessao, aluno, Instant.now())));

        assertThat(servico.listarDaSessao(SESSAO_ID, 1L, false)).isEmpty();
        assertThat(servico.listarDaSessao(SESSAO_ID, 3L, true)).isEmpty();
    }

    @Test
    void nomeDoArquivoPerdeAPastaEOsCaracteresDeControle() {
        assertThat(MaterialService.limparNome("../../etc/\"passwd\".pdf")).isEqualTo("passwd.pdf");
        assertThat(MaterialService.limparNome("   ")).isEqualTo("arquivo");
        assertThat(MaterialService.extensao("Aula.PPTX")).isEqualTo("pptx");
        assertThat(MaterialService.extensao("sem-extensao")).isEmpty();
    }

    private static Usuario usuario(Long id, String nome, PapelUsuario papel) {
        Usuario usuario = new Usuario(nome, nome.toLowerCase() + "@x.com", papel);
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
