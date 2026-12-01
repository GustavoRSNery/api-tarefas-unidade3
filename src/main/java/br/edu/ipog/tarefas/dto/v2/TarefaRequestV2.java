package br.edu.ipog.tarefas.dto.v2;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(name = "TarefaRequestV2", description = "Corpo de criacao/atualizacao na v2 (acrescenta prioridade)")
public record TarefaRequestV2(
        @NotBlank(message = "o titulo e obrigatorio")
        @Size(min = 3, max = 100, message = "o titulo deve ter entre 3 e 100 caracteres")
        @Schema(example = "Entregar trabalho da unidade 3", requiredMode = Schema.RequiredMode.REQUIRED)
        String titulo,

        @Size(max = 500, message = "a descricao deve ter no maximo 500 caracteres")
        @Schema(example = "Versionamento, excecoes e Swagger")
        String descricao,

        @Schema(description = "Opcional; padrao PENDENTE", example = "EM_ANDAMENTO")
        StatusTarefa status,

        @Schema(description = "Opcional; padrao MEDIA na criacao, mantem a atual na atualizacao", example = "ALTA")
        Prioridade prioridade,

        @Schema(description = "Formato yyyy-MM-dd; na criacao nao pode estar no passado", example = "2026-12-15")
        LocalDate dataLimite) {
}
