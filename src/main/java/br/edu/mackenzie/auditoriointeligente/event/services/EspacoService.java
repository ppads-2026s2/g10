package br.edu.mackenzie.auditoriointeligente.event.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;

import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.StatusEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EspacoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;

@Service
public class EspacoService {

    private final EspacoRepository espacoRepository;
    private final SessaoRepository sessaoRepository;

    public EspacoService(EspacoRepository espacoRepository, SessaoRepository sessaoRepository) {
        this.espacoRepository = espacoRepository;
        this.sessaoRepository = sessaoRepository;
    }

    public List<Espaco> listarTodos() {
        return espacoRepository.findAll();
    }

    public Espaco buscarPorId(Long id) {
        return espacoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Espaço não encontrado: " + id));
    }

    public Espaco criar(Espaco espaco) {
        validarCamposConforme(espaco);
        validarNomeUnico(espaco, null);
        if (espaco.getStatus() == null) {
            espaco.setStatus(StatusEspaco.ATIVO);
        }
        return espacoRepository.save(espaco);
    }

    public Espaco atualizar(Long id, Espaco dadosAtualizados) {
        Espaco existente = buscarPorId(id);
        validarCamposConforme(dadosAtualizados);
        validarNomeUnico(dadosAtualizados, id);

        existente.setNome(dadosAtualizados.getNome());
        existente.setTipo(dadosAtualizados.getTipo());
        existente.setPredio(dadosAtualizados.getPredio());
        existente.setCapacidade(dadosAtualizados.getCapacidade());
        existente.setRecursos(dadosAtualizados.getRecursos());
        existente.setPlataformaOnline(dadosAtualizados.getPlataformaOnline());
        existente.setLinkOnline(dadosAtualizados.getLinkOnline());
        existente.setStatus(dadosAtualizados.getStatus());
        existente.setObservacao(dadosAtualizados.getObservacao());

        return espacoRepository.save(existente);
    }

    public void excluir(Long id) {
        Espaco existente = buscarPorId(id);
        espacoRepository.delete(existente);
    }

    private void validarCamposConforme(Espaco espaco) {
        if (espaco.getTipo() == null) {
            throw new IllegalArgumentException("Tipo do espaço é obrigatório.");
        }

        boolean precisaDeInfraFisica = espaco.getTipo() != TipoEspaco.ONLINE;
        boolean precisaDePlataformaOnline = espaco.getTipo() != TipoEspaco.FISICO;

        if (precisaDeInfraFisica && espaco.getPredio() == null) {
            throw new IllegalArgumentException(
                    "Prédio é obrigatório para espaços do tipo " + espaco.getTipo() + ".");
        }
        if (precisaDeInfraFisica && (espaco.getCapacidade() == null || espaco.getCapacidade() <= 0)) {
            throw new IllegalArgumentException(
                    "Capacidade (maior que zero) é obrigatória para espaços do tipo " + espaco.getTipo() + ".");
        }
        if (precisaDePlataformaOnline
                && (espaco.getPlataformaOnline() == null || espaco.getPlataformaOnline().isBlank())) {
            throw new IllegalArgumentException(
                    "Plataforma online é obrigatória para espaços do tipo " + espaco.getTipo() + ".");
        }
    }

    private void validarNomeUnico(Espaco espaco, Long idAtual) {
        Espaco duplicado = (espaco.getPredio() != null
                ? espacoRepository.findByNomeIgnoreCaseAndPredioId(espaco.getNome(), espaco.getPredio().getId())
                : espacoRepository.findByNomeIgnoreCaseAndPredioIsNull(espaco.getNome()))
                .orElse(null);

        boolean conflitaComOutroRegistro = duplicado != null
                && (idAtual == null || !duplicado.getId().equals(idAtual));

        if (conflitaComOutroRegistro) {
            throw new RegraDeNegocioException(
                    "Já existe um espaço chamado '" + espaco.getNome() + "' nesse mesmo local.");
        }
    }

    public String calcularStatusExibicao(Espaco espaco, LocalDateTime agora) {
        if (espaco.getStatus() == StatusEspaco.INATIVO) {
            return "INATIVO";
        }
        LocalDate dataRef = agora.toLocalDate();
        LocalTime horaRef = agora.toLocalTime();
        boolean emAndamento = !sessaoRepository
                .findSessoesEmAndamento(espaco.getId(), dataRef, horaRef)
                .isEmpty();
        return emAndamento ? "OCUPADO" : "ATIVO";
    }
}