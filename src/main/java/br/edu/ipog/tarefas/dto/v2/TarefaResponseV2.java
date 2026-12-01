package br.edu.ipog.tarefas.dto.v2;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(name = "TarefaResponseV2")
public record TarefaResponseV2(
        @Schema(example = "1") Long id,
        @Schema(example = "Entregar trabalho da unidade 3") String titulo,
        @Schema(example = "Versionamento, exceções e Swagger") String descricao,
        @Schema(example = "EM_ANDAMENTO") StatusTarefa status,
        @Schema(example = "ALTA") Prioridade prioridade,
        @Schema(example = "2026-12-15") LocalDate dataLimite,
        @Schema(description = "Prazo vencido e tarefa não concluída", example = "false") boolean atrasada,
        LocalDateTime criadaEm,
        LocalDateTime atualizadaEm) {
}
