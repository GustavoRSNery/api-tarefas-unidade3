package tasks.dto.v2;

import tasks.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(name = "StatusRequestV2", description = "Troca so o status da tarefa (PATCH)")
public record StatusRequestV2(
        @NotNull(message = "o status e obrigatorio")
        @Schema(example = "CONCLUIDA", requiredMode = Schema.RequiredMode.REQUIRED)
        StatusTarefa status) {
}
