package br.edu.ipog.tarefas.dto.v1;

import br.edu.ipog.tarefas.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(name = "TarefaRequestV1", description = "Corpo de criação/atualização na v1")
public record TarefaRequestV1(
        @NotBlank(message = "o título é obrigatório")
        @Size(min = 3, max = 100, message = "o título deve ter entre 3 e 100 caracteres")
        @Schema(example = "Estudar Spring Boot", requiredMode = Schema.RequiredMode.REQUIRED)
        String titulo,

        @Size(max = 500, message = "a descrição deve ter no máximo 500 caracteres")
        @Schema(example = "Capítulo de versionamento e tratamento de erros")
        String descricao,

        @Schema(description = "Opcional; padrão PENDENTE", example = "PENDENTE")
        StatusTarefa status,

        @Schema(description = "Formato yyyy-MM-dd; na criação não pode estar no passado", example = "2026-12-15")
        LocalDate dataLimite) {
}
