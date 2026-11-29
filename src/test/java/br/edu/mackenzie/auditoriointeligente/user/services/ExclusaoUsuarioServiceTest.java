package br.edu.mackenzie.auditoriointeligente.user.services;

import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialRepository;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExclusaoUsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private InscricaoRepository inscricaoRepository;
    private InscricaoService inscricaoService;
    private CertificadoRepository certificadoRepository;
    private MaterialRepository materialRepository;
    private ExclusaoUsuarioService servico;
    private Usuario aluno;

    @BeforeEach
    void setUp() {
        usuarioRepository = Mockito.mock(UsuarioRepository.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        inscricaoService = Mockito.mock(InscricaoService.class);
        certificadoRepository = Mockito.mock(CertificadoRepository.class);
        materialRepository = Mockito.mock(MaterialRepository.class);
        servico = new ExclusaoUsuarioService(usuarioRepository, inscricaoRepository, inscricaoService,
                certificadoRepository, materialRepository);
        aluno = new Usuario("Conta de Teste", "teste@x.com", PapelUsuario.PARTICIPANTE);
        when(usuarioRepository.findComBloqueioById(5L)).thenReturn(Optional.of(aluno));
    }

    @Test
    void excluiContaSemHistoricoApagandoAsInscricoesAntes() {
        servico.excluir(5L, 9L);

        InOrder ordem = inOrder(inscricaoService, usuarioRepository);
        ordem.verify(inscricaoService).removerInscricoesDoUsuario(5L);
        ordem.verify(usuarioRepository).delete(aluno);
    }

    @Test
    void ninguemExcluiAPropriaConta() {
        assertThatThrownBy(() -> servico.excluir(9L, 9L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("própria conta");
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    void naoExcluiQuemTemPresencaOuCertificado() {
        when(inscricaoRepository.existsByUsuarioIdAndPresenteEmIsNotNull(5L)).thenReturn(true);
        when(certificadoRepository.existsByUsuarioId(5L)).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(5L, 9L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("presença registrada")
                .hasMessageContaining("certificados emitidos")
                .hasMessageContaining("mude o papel");
        verify(inscricaoService, never()).removerInscricoesDoUsuario(any());
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    void naoExcluiQuemAtuouComoAssistenteOuOrganizador() {
        when(inscricaoRepository.existsByPresencaRegistradaPorId(5L)).thenReturn(true);
        when(materialRepository.existsByEnviadoPorId(5L)).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(5L, 9L))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("como assistente")
                .hasMessageContaining("enviou materiais");
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    void usuarioInexistente() {
        assertThatThrownBy(() -> servico.excluir(77L, 9L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
