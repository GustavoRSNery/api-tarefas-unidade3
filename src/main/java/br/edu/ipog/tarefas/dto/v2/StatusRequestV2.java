package br.edu.ipog.tarefas.dto.v2;

import br.edu.ipog.tarefas.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(name = "StatusRequestV2", description = "Troca só o status da tarefa (PATCH)")
public record StatusRequestV2(
        @NotNull(message = "o status é obrigatório")
        @Schema(example = "CONCLUIDA", requiredMode = Schema.RequiredMode.REQUIRED)
        StatusTarefa status) {
}
