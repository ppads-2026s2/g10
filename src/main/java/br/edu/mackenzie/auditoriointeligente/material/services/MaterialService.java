package br.edu.mackenzie.auditoriointeligente.material.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.material.entities.Material;
import br.edu.mackenzie.auditoriointeligente.material.entities.MaterialConteudo;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialConteudoRepository;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialRepository;
import br.edu.mackenzie.auditoriointeligente.notification.services.NotificacaoService;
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
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Materiais das sessões (slides, apostilas...).
 *
 * <ul>
 *   <li><b>Enviar e excluir</b>: organizador (rotas /api/gestao/**).</li>
 *   <li><b>Ver e baixar</b>: organizador e assistente sempre; participante só se tiver inscrição
 *       CONFIRMADA na sessão (antes, durante ou depois dela).</li>
 *   <li>Limite de tamanho e extensões aceitas em {@code app.materiais.*}.</li>
 *   <li>Quem está confirmado na sessão é avisado (notificação e e-mail) quando chega material novo.</li>
 * </ul>
 */
@Service
public class MaterialService {

    private static final long MEGABYTE = 1024L * 1024L;

    private final MaterialRepository materialRepository;
    private final MaterialConteudoRepository conteudoRepository;
    private final SessaoRepository sessaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InscricaoRepository inscricaoRepository;
    private final NotificacaoService notificacaoService;
    private final Clock clock;
    private final long tamanhoMaximoMb;
    private final Set<String> extensoesAceitas;

    public MaterialService(MaterialRepository materialRepository, MaterialConteudoRepository conteudoRepository,
                           SessaoRepository sessaoRepository, UsuarioRepository usuarioRepository,
                           InscricaoRepository inscricaoRepository, NotificacaoService notificacaoService,
                           Clock clock,
                           @Value("${app.materiais.tamanho-maximo-mb:20}") long tamanhoMaximoMb,
                           @Value("${app.materiais.extensoes:pdf,ppt,pptx,odp,doc,docx,zip}") String extensoes) {
        this.materialRepository = materialRepository;
        this.conteudoRepository = conteudoRepository;
        this.sessaoRepository = sessaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
        this.tamanhoMaximoMb = tamanhoMaximoMb;
        this.extensoesAceitas = Arrays.stream(extensoes.split(","))
                .map(e -> e.trim().toLowerCase(Locale.ROOT))
                .filter(e -> !e.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    // ------------------------------------------------------------------
    // Organizador
    // ------------------------------------------------------------------

    @Transactional
    public Material enviar(Long sessaoId, String titulo, String nomeOriginal, String tipoConteudo,
                           byte[] conteudo, Long organizadorId) {
        Sessao sessao = sessaoRepository.findById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId));
        if (conteudo == null || conteudo.length == 0) {
            throw new IllegalArgumentException("O arquivo está vazio.");
        }
        if (conteudo.length > tamanhoMaximoMb * MEGABYTE) {
            throw new RegraDeNegocioException(String.format(Locale.ROOT,
                    "O arquivo tem %.1f MB; o limite é %d MB.", conteudo.length / (double) MEGABYTE, tamanhoMaximoMb));
        }
        String nomeArquivo = limparNome(nomeOriginal);
        String extensao = extensao(nomeArquivo);
        if (!extensoesAceitas.contains(extensao)) {
            throw new RegraDeNegocioException("Tipo de arquivo não aceito"
                    + (extensao.isEmpty() ? "" : " (." + extensao + ")")
                    + ". Aceitos: " + String.join(", ", extensoesAceitas) + ".");
        }
        String tituloFinal = StringUtils.hasText(titulo) ? cortar(titulo.trim(), 200) : semExtensao(nomeArquivo);
        String tipo = StringUtils.hasText(tipoConteudo) ? cortar(tipoConteudo.trim(), 150) : "application/octet-stream";
        Usuario organizador = usuarioRepository.findById(organizadorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + organizadorId));

        Material material = materialRepository.save(
                new Material(sessao, tituloFinal, nomeArquivo, tipo, conteudo.length, organizador, clock.instant()));
        conteudoRepository.save(new MaterialConteudo(material, conteudo));
        avisarInscritos(sessao, material);
        return material;
    }

    @Transactional
    public void excluir(Long materialId) {
        Material material = buscar(materialId);
        conteudoRepository.deleteById(materialId);
        materialRepository.delete(material);
    }

    // ------------------------------------------------------------------
    // Todos (com regra de acesso)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Material> listarDaSessao(Long sessaoId, Long usuarioId, boolean gestor) {
        verificarAcesso(sessaoId, usuarioId, gestor);
        return materialRepository.findBySessaoIdOrderByEnviadoEmAscIdAsc(sessaoId);
    }

    @Transactional(readOnly = true)
    public ArquivoMaterial baixar(Long materialId, Long usuarioId, boolean gestor) {
        Material material = buscar(materialId);
        verificarAcesso(material.getSessao().getId(), usuarioId, gestor);
        MaterialConteudo conteudo = conteudoRepository.findById(materialId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Arquivo do material não encontrado: " + materialId));
        return new ArquivoMaterial(material, conteudo.getConteudo());
    }

    /** Material + bytes, para o download. */
    public record ArquivoMaterial(Material material, byte[] conteudo) {
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Material buscar(Long materialId) {
        return materialRepository.findById(materialId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Material não encontrado: " + materialId));
    }

    private void verificarAcesso(Long sessaoId, Long usuarioId, boolean gestor) {
        if (!sessaoRepository.existsById(sessaoId)) {
            throw new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId);
        }
        if (gestor) {
            return;
        }
        boolean confirmado = inscricaoRepository.findFirstBySessaoIdAndUsuarioIdAndStatusIn(
                sessaoId, usuarioId, EnumSet.of(StatusInscricao.CONFIRMADA)).isPresent();
        if (!confirmado) {
            throw new AcessoNegadoException("Os materiais desta sessão são só para quem tem inscrição confirmada nela.");
        }
    }

    private void avisarInscritos(Sessao sessao, Material material) {
        List<Inscricao> confirmadas = inscricaoRepository
                .findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(sessao.getId(), StatusInscricao.CONFIRMADA);
        for (Inscricao inscricao : confirmadas) {
            if (inscricao.getUsuario() != null) {
                notificacaoService.notificar(inscricao.getUsuario(),
                        "Novo material: " + sessao.getTitulo(),
                        "O material \"" + material.getTitulo() + "\" foi compartilhado na sessão \""
                                + sessao.getTitulo() + "\" (" + sessao.getEvento().getTitulo() + ").\n"
                                + "Ele está em \"Minhas inscrições\" → \"Materiais\".");
            }
        }
    }

    /** Só o nome (sem pasta), sem caracteres de controle, com no máximo 255 caracteres. */
    static String limparNome(String nomeOriginal) {
        String nome = nomeOriginal == null ? "" : nomeOriginal;
        nome = nome.substring(Math.max(nome.lastIndexOf('/'), nome.lastIndexOf('\\')) + 1);
        nome = nome.replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (nome.isEmpty()) {
            nome = "arquivo";
        }
        if (nome.length() > 255) {
            String ext = extensao(nome);
            nome = nome.substring(0, 255 - ext.length() - 1) + "." + ext;
        }
        return nome;
    }

    static String extensao(String nome) {
        int ponto = nome.lastIndexOf('.');
        return ponto < 0 || ponto == nome.length() - 1 ? "" : nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
    }

    private static String semExtensao(String nome) {
        int ponto = nome.lastIndexOf('.');
        return cortar(ponto > 0 ? nome.substring(0, ponto) : nome, 200);
    }

    private static String cortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
