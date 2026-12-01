package tasks.mapper;

import tasks.dto.v1.TarefaRequestV1;
import tasks.dto.v1.TarefaResponseV1;
import tasks.dto.v2.TarefaRequestV2;
import tasks.dto.v2.TarefaResponseV2;
import tasks.model.Tarefa;
import tasks.service.DadosTarefa;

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
