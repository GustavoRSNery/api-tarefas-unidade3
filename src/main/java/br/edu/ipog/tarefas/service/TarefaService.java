package br.edu.ipog.tarefas.service;

import br.edu.ipog.tarefas.exception.RecursoNaoEncontradoException;
import br.edu.ipog.tarefas.exception.RegraDeNegocioException;
import br.edu.ipog.tarefas.exception.ValidacaoException;
import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.model.Tarefa;
import br.edu.ipog.tarefas.repository.TarefaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Regras de negocio das tarefas. Uma unica implementacao atende todas as versoes da API. */
@Service
@Transactional(readOnly = true)
public class TarefaService {

    private final TarefaRepository repositorio;

    public TarefaService(TarefaRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Tarefa> listarTodas() {
        return repositorio.findAll(Sort.by("id"));
    }

    public Page<Tarefa> buscar(StatusTarefa status, Prioridade prioridade, Pageable pageable) {
        return repositorio.buscar(status, prioridade, pageable);
    }

    public Tarefa buscarPorId(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tarefa", id));
    }

    @Transactional
    public Tarefa criar(DadosTarefa dados) {
        String titulo = dados.titulo().strip();
        if (dados.dataLimite() != null && dados.dataLimite().isBefore(LocalDate.now())) {
            throw new ValidacaoException("dataLimite",
                    "a data limite nao pode estar no passado",
                    "Informe uma data de hoje em diante, no formato yyyy-MM-dd.");
        }
        validarTituloUnico(titulo, null);
        Tarefa tarefa = new Tarefa();
        aplicar(tarefa, dados, titulo);
        return repositorio.save(tarefa);
    }

    @Transactional
    public Tarefa atualizar(Long id, DadosTarefa dados) {
        Tarefa tarefa = buscarPorId(id);
        String titulo = dados.titulo().strip();
        validarTituloUnico(titulo, id);
        aplicar(tarefa, dados, titulo);
        return repositorio.save(tarefa);
    }

    @Transactional
    public Tarefa alterarStatus(Long id, StatusTarefa novoStatus) {
        Tarefa tarefa = buscarPorId(id);
        if (tarefa.getStatus() == novoStatus) {
            throw new RegraDeNegocioException(
                    "A tarefa " + id + " ja esta com o status " + novoStatus + ".",
                    "Envie um status diferente do atual.");
        }
        if (tarefa.getStatus() == StatusTarefa.CONCLUIDA) {
            // reabrir: o titulo nao pode colidir com outra tarefa em aberto
            validarTituloUnico(tarefa.getTitulo(), id);
        }
        tarefa.setStatus(novoStatus);
        return repositorio.save(tarefa);
    }

    @Transactional
    public void excluir(Long id) {
        repositorio.delete(buscarPorId(id));
    }

    private void aplicar(Tarefa tarefa, DadosTarefa dados, String tituloNormalizado) {
        tarefa.setTitulo(tituloNormalizado);
        tarefa.setDescricao(dados.descricao() == null || dados.descricao().isBlank()
                ? null : dados.descricao().strip());
        tarefa.setStatus(dados.status() == null ? StatusTarefa.PENDENTE : dados.status());
        if (dados.prioridade() != null) {
            tarefa.setPrioridade(dados.prioridade());
        }
        tarefa.setDataLimite(dados.dataLimite());
    }

    private void validarTituloUnico(String titulo, Long ignorarId) {
        if (repositorio.existeTituloEmAberto(titulo, ignorarId)) {
            throw new RegraDeNegocioException(
                    "Ja existe uma tarefa em aberto com o titulo '" + titulo + "'.",
                    "Use outro titulo, ou conclua/exclua a tarefa existente antes.");
        }
    }
}
