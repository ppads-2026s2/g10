package br.edu.mackenzie.auditoriointeligente.event.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;
import br.edu.mackenzie.auditoriointeligente.event.repositories.CampusRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.PredioRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CampusService {

    private final CampusRepository campusRepository;
    private final PredioRepository predioRepository;

    public CampusService(CampusRepository campusRepository, PredioRepository predioRepository) {
        this.campusRepository = campusRepository;
        this.predioRepository = predioRepository;
    }

    public List<Campus> listarTodos() {
        return campusRepository.findAll();
    }

    public Campus buscarPorId(Long id) {
        return campusRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Campus não encontrado: " + id));
    }

    public Campus criar(Campus campus) {
        validarNomeUnico(campus.getNome());
        return campusRepository.save(campus);
    }

    public Campus atualizar(Long id, Campus dadosAtualizados) {
        Campus existente = buscarPorId(id);
        if (!existente.getNome().equalsIgnoreCase(dadosAtualizados.getNome())) {
            validarNomeUnico(dadosAtualizados.getNome());
        }
        existente.setNome(dadosAtualizados.getNome());
        existente.setCidade(dadosAtualizados.getCidade());
        existente.setAtivo(dadosAtualizados.isAtivo());
        return campusRepository.save(existente);
    }

    public void excluir(Long id) {
        Campus existente = buscarPorId(id);
        boolean temPredioVinculado = !predioRepository.findByCampusId(id).isEmpty();
        if (temPredioVinculado) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir o campus '" + existente.getNome()
                            + "' porque existem prédios cadastrados nele. Exclua ou realoque os prédios primeiro.");
        }
        campusRepository.delete(existente);
    }

    private void validarNomeUnico(String nome) {
        if (campusRepository.existsByNomeIgnoreCase(nome)) {
            throw new RegraDeNegocioException("Já existe um campus com o nome '" + nome + "'.");
        }
    }
}
