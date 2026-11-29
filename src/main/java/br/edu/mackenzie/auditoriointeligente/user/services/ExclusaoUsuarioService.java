package br.edu.mackenzie.auditoriointeligente.user.services;

import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.material.repositories.MaterialRepository;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Exclusão de conta pelo organizador.
 *
 * <ul>
 *   <li>Ninguém exclui a própria conta (assim sempre sobra pelo menos um organizador).</li>
 *   <li>Contas com histórico que precisa ficar guardado NÃO são excluídas: presença registrada,
 *       certificado emitido, ou atuação como assistente/organizador (registrou presenças ou extras,
 *       enviou materiais, revogou certificados). Nesses casos, mude o papel da pessoa.</li>
 *   <li>Nos outros casos (ex.: contas de teste): as inscrições são apagadas, a fila de espera anda
 *       onde ela ocupava vaga, e as notificações vão junto (on delete cascade no banco).</li>
 * </ul>
 */
@Service
public class ExclusaoUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final InscricaoRepository inscricaoRepository;
    private final InscricaoService inscricaoService;
    private final CertificadoRepository certificadoRepository;
    private final MaterialRepository materialRepository;

    public ExclusaoUsuarioService(UsuarioRepository usuarioRepository, InscricaoRepository inscricaoRepository,
                                  InscricaoService inscricaoService, CertificadoRepository certificadoRepository,
                                  MaterialRepository materialRepository) {
        this.usuarioRepository = usuarioRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.inscricaoService = inscricaoService;
        this.certificadoRepository = certificadoRepository;
        this.materialRepository = materialRepository;
    }

    @Transactional
    public void excluir(Long usuarioId, Long organizadorId) {
        if (usuarioId.equals(organizadorId)) {
            throw new RegraDeNegocioException("Você não pode excluir a sua própria conta.");
        }
        // Trava a linha da pessoa: uma inscrição dela feita neste instante espera a exclusão terminar.
        Usuario usuario = usuarioRepository.findComBloqueioById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + usuarioId));

        List<String> motivos = new ArrayList<>();
        if (inscricaoRepository.existsByUsuarioIdAndPresenteEmIsNotNull(usuarioId)) {
            motivos.add("tem presença registrada em sessões");
        }
        if (certificadoRepository.existsByUsuarioId(usuarioId)) {
            motivos.add("tem certificados emitidos");
        }
        if (inscricaoRepository.existsByRegistradaPorId(usuarioId)
                || inscricaoRepository.existsByPresencaRegistradaPorId(usuarioId)) {
            motivos.add("registrou presenças ou extras como assistente");
        }
        if (materialRepository.existsByEnviadoPorId(usuarioId)) {
            motivos.add("enviou materiais de sessões");
        }
        if (certificadoRepository.existsByRevogadoPorId(usuarioId)) {
            motivos.add("revogou certificados");
        }
        if (!motivos.isEmpty()) {
            throw new RegraDeNegocioException("Não é possível excluir " + usuario.getNome() + ": a conta "
                    + String.join(", ", motivos) + ". Esse histórico precisa ser mantido. "
                    + "Se a pessoa não deve mais administrar, mude o papel dela para Participante.");
        }

        inscricaoService.removerInscricoesDoUsuario(usuarioId);
        usuarioRepository.delete(usuario);
    }
}
