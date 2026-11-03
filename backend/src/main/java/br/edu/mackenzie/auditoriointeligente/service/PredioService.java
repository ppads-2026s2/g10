package br.edu.mackenzie.auditoriointeligente.service;

import br.edu.mackenzie.auditoriointeligente.model.Campus;
import br.edu.mackenzie.auditoriointeligente.model.Predio;
import br.edu.mackenzie.auditoriointeligente.repository.EspacoRepository;
import br.edu.mackenzie.auditoriointeligente.repository.PredioRepository;
import br.edu.mackenzie.auditoriointeligente.service.exception.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.service.exception.RegraDeNegocioException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PredioService {

    private final PredioRepository predioRepository;
    private final EspacoRepository espacoRepository;
    private final CampusService campusService;

    public PredioService(PredioRepository predioRepository, EspacoRepository espacoRepository,
                          CampusService campusService) {
        this.predioRepository = predioRepository;
        this.espacoRepository = espacoRepository;
        this.campusService = campusService;
    }

    public List<Predio> listarTodos() {
        return predioRepository.findAll();
    }

    public List<Predio> listarPorCampus(Long campusId) {
        return predioRepository.findByCampusId(campusId);
    }

    public Predio buscarPorId(Long id) {
        return predioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Prédio não encontrado: " + id));
    }

    public Predio criar(Long campusId, Predio predio) {
        Campus campus = campusService.buscarPorId(campusId);
        predio.setCampus(campus);
        return predioRepository.save(predio);
    }

    public Predio atualizar(Long id, Predio dadosAtualizados) {
        Predio existente = buscarPorId(id);
        existente.setNome(dadosAtualizados.getNome());
        existente.setAtivo(dadosAtualizados.isAtivo());
        return predioRepository.save(existente);
    }

    public void excluir(Long id) {
        Predio existente = buscarPorId(id);
        boolean temEspacoVinculado = !espacoRepository.findByPredioId(id).isEmpty();
        if (temEspacoVinculado) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir o prédio '" + existente.getNome()
                            + "' porque existem espaços cadastrados nele. Exclua ou realoque os espaços primeiro.");
        }
        predioRepository.delete(existente);
    }
}
