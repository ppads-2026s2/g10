package br.edu.mackenzie.auditoriointeligente.user.services;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import br.edu.mackenzie.auditoriointeligente.user.exceptions.CredenciaisInvalidasException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Cadastro, login com senha e login Microsoft (SSO). */
class UsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private UsuarioService usuarioService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // custo baixo: teste rápido

    @BeforeEach
    void setUp() {
        usuarioRepository = Mockito.mock(UsuarioRepository.class);
        usuarioService = new UsuarioService(usuarioRepository, passwordEncoder);
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void autocadastroSempreCriaParticipanteComSenhaCriptografada() {
        Usuario novo = usuarioService.cadastrarParticipante("Ana", " Ana@Aluno.com ", "segredo123");

        assertThat(novo.getPapel()).isEqualTo(PapelUsuario.PARTICIPANTE);
        assertThat(novo.getEmail()).isEqualTo("ana@aluno.com");
        assertThat(novo.getSenhaHash()).isNotEqualTo("segredo123");
        assertThat(passwordEncoder.matches("segredo123", novo.getSenhaHash())).isTrue();
    }

    @Test
    void naoPermiteDuasContasComOMesmoEmail() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@aluno.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.cadastrarParticipante("Ana", "ana@aluno.com", "segredo123"))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void loginComSenhaErradaEhRecusado() {
        Usuario ana = new Usuario("Ana", "ana@aluno.com", PapelUsuario.PARTICIPANTE);
        ana.setSenhaHash(passwordEncoder.encode("segredo123"));
        when(usuarioRepository.findByEmailIgnoreCase("ana@aluno.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> usuarioService.autenticar("ana@aluno.com", "errada"))
                .isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(usuarioService.autenticar("ANA@aluno.com", "segredo123")).isSameAs(ana);
    }

    @Test
    void loginMicrosoftNaoAssumeContaExistenteSoPorTerOMesmoEmail() {
        // Proteção contra "nOAuth": o e-mail vindo da Microsoft (tenant common) não é garantido.
        when(usuarioRepository.findByMicrosoftId("oid-123")).thenReturn(Optional.empty());
        when(usuarioRepository.existsByEmailIgnoreCase("henrique@mackenzista.com.br")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.entrarComMicrosoft("oid-123", "Henrique@Mackenzista.com.br", "Henrique S."))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessageContaining("Entre com e-mail e senha");
        Mockito.verify(usuarioRepository, Mockito.never()).save(any());
    }

    @Test
    void loginMicrosoftDeQuemJaEntrouAntesDevolveAMesmaConta() {
        Usuario jaCadastrado = new Usuario("Aluno", "10308763@mackenzista.com.br", PapelUsuario.ASSISTENTE);
        jaCadastrado.setMicrosoftId("oid-123");
        when(usuarioRepository.findByMicrosoftId("oid-123")).thenReturn(Optional.of(jaCadastrado));

        assertThat(usuarioService.entrarComMicrosoft("oid-123", "10308763@mackenzista.com.br", "Aluno"))
                .isSameAs(jaCadastrado);
    }

    @Test
    void primeiroLoginMicrosoftCriaParticipanteSemSenha() {
        when(usuarioRepository.findByMicrosoftId("oid-999")).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmailIgnoreCase("10308763@mackenzista.com.br")).thenReturn(Optional.empty());

        Usuario novo = usuarioService.entrarComMicrosoft("oid-999", "10308763@mackenzista.com.br", "Aluno Mackenzie");

        assertThat(novo.getPapel()).isEqualTo(PapelUsuario.PARTICIPANTE);
        assertThat(novo.temSenha()).isFalse();
        assertThat(novo.getMicrosoftId()).isEqualTo("oid-999");
    }

    @Test
    void organizadorNaoPodeMudarOProprioPapel() {
        assertThatThrownBy(() -> usuarioService.alterarPapel(1L, PapelUsuario.PARTICIPANTE, 1L))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
