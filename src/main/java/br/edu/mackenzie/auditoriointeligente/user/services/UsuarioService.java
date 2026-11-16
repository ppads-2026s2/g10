package br.edu.mackenzie.auditoriointeligente.user.services;

import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import br.edu.mackenzie.auditoriointeligente.user.exceptions.CredenciaisInvalidasException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

/**
 * Contas de usuário: cadastro de participante, login com senha, login Microsoft (SSO),
 * troca de senha e mudança de papel pelo organizador.
 */
@Service
public class UsuarioService {

    static final int TAMANHO_MINIMO_SENHA = 6;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Autocadastro: quem se cadastra sozinho é sempre PARTICIPANTE. */
    @Transactional
    public Usuario cadastrarParticipante(String nome, String email, String senha) {
        String emailNormalizado = Usuario.normalizarEmail(email);
        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new RegraDeNegocioException("Já existe uma conta com o e-mail " + emailNormalizado + ".");
        }
        validarSenha(senha);
        Usuario usuario = new Usuario(nome.trim(), emailNormalizado, PapelUsuario.PARTICIPANTE);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario autenticar(String email, String senha) {
        // Mesma mensagem para "e-mail não existe" e "senha errada": não revela quais e-mails têm conta.
        CredenciaisInvalidasException invalidas = new CredenciaisInvalidasException("E-mail ou senha inválidos.");
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(Usuario.normalizarEmail(email))
                .orElseThrow(() -> invalidas);
        if (!usuario.temSenha()) {
            throw new CredenciaisInvalidasException(
                    "Esta conta foi criada com o login Microsoft. Use o botão \"Entrar com Microsoft\".");
        }
        if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw invalidas;
        }
        return usuario;
    }

    /**
     * Login Microsoft: procura pela conta Microsoft; se não achar, cria um PARTICIPANTE novo.
     *
     * Segurança: NÃO ligamos a conta Microsoft a uma conta que já existe só porque o e-mail é igual.
     * Com o tenant "common", a Microsoft aceita contas de qualquer organização, e o e-mail informado
     * por uma organização qualquer não é garantido. Quem controla a própria organização no Entra ID
     * poderia declarar o e-mail de outra pessoa e "assumir" a conta dela (ataque conhecido como nOAuth).
     * Por isso, se já existe conta com esse e-mail criada com senha, a pessoa deve entrar com a senha.
     */
    @Transactional
    public Usuario entrarComMicrosoft(String microsoftId, String email, String nome) {
        if (!StringUtils.hasText(microsoftId) || !StringUtils.hasText(email)) {
            throw new CredenciaisInvalidasException("A Microsoft não informou o e-mail desta conta.");
        }
        Optional<Usuario> porMicrosoft = usuarioRepository.findByMicrosoftId(microsoftId);
        if (porMicrosoft.isPresent()) {
            return porMicrosoft.get();
        }
        String emailNormalizado = Usuario.normalizarEmail(email);
        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new CredenciaisInvalidasException("Já existe uma conta com o e-mail " + emailNormalizado
                    + " criada com senha. Entre com e-mail e senha.");
        }
        String nomeExibido = StringUtils.hasText(nome) ? nome.trim() : emailNormalizado;
        Usuario novo = new Usuario(nomeExibido, emailNormalizado, PapelUsuario.PARTICIPANTE);
        novo.setMicrosoftId(microsoftId);
        return usuarioRepository.save(novo);
    }

    @Transactional
    public void trocarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        Usuario usuario = buscarPorId(usuarioId);
        // Quem só tem login Microsoft pode criar uma senha sem informar a "atual".
        if (usuario.temSenha() && (senhaAtual == null || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash()))) {
            throw new RegraDeNegocioException("A senha atual não confere.");
        }
        validarSenha(novaSenha);
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario alterarPapel(Long usuarioId, PapelUsuario novoPapel, Long organizadorId) {
        if (usuarioId.equals(organizadorId)) {
            // Evita que o último organizador se rebaixe sem querer e ninguém mais consiga administrar.
            throw new RegraDeNegocioException("Você não pode alterar o seu próprio papel.");
        }
        Usuario usuario = buscarPorId(usuarioId);
        usuario.setPapel(novoPapel);
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(Usuario.normalizarEmail(email));
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException("A senha precisa ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
    }
}
