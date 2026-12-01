package br.edu.ipog.tarefas.dto.v1;

import br.edu.ipog.tarefas.model.StatusTarefa;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Contrato da v1 — CONGELADO: novos campos entram só na v2, para não quebrar clientes. */
@Schema(name = "TarefaResponseV1")
public record TarefaResponseV1(
        @Schema(example = "1") Long id,
        @Schema(example = "Estudar Spring Boot") String titulo,
        @Schema(example = "Capítulo de versionamento e tratamento de erros") String descricao,
        @Schema(example = "PENDENTE") StatusTarefa status,
        @Schema(example = "2026-12-15") LocalDate dataLimite,
        LocalDateTime criadaEm,
        LocalDateTime atualizadaEm) {
}
