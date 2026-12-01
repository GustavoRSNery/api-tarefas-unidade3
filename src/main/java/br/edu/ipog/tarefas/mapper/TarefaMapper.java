package br.edu.ipog.tarefas.mapper;

import br.edu.ipog.tarefas.dto.v1.TarefaRequestV1;
import br.edu.ipog.tarefas.dto.v1.TarefaResponseV1;
import br.edu.ipog.tarefas.dto.v2.TarefaRequestV2;
import br.edu.ipog.tarefas.dto.v2.TarefaResponseV2;
import br.edu.ipog.tarefas.model.Tarefa;
import br.edu.ipog.tarefas.service.DadosTarefa;

/** Conversoes DTO ⇄ entidade, separadas por versao. Unico ponto que conhece os dois lados. */
public final class TarefaMapper {

    private TarefaMapper() {
    }

    public static DadosTarefa paraDados(TarefaRequestV1 req) {
        // v1 nao conhece prioridade: null = "nao mexer"
        return new DadosTarefa(req.titulo(), req.descricao(), req.status(), null, req.dataLimite());
    }

    public static DadosTarefa paraDados(TarefaRequestV2 req) {
        return new DadosTarefa(req.titulo(), req.descricao(), req.status(), req.prioridade(), req.dataLimite());
    }

    public static TarefaResponseV1 paraV1(Tarefa t) {
        return new TarefaResponseV1(t.getId(), t.getTitulo(), t.getDescricao(), t.getStatus(),
                t.getDataLimite(), t.getCriadaEm(), t.getAtualizadaEm());
    }

    public static TarefaResponseV2 paraV2(Tarefa t) {
        return new TarefaResponseV2(t.getId(), t.getTitulo(), t.getDescricao(), t.getStatus(),
                t.getPrioridade(), t.getDataLimite(), t.isAtrasada(), t.getCriadaEm(), t.getAtualizadaEm());
    }
}
