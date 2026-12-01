package br.edu.ipog.tarefas.dto.comum;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

/** Formato ÚNICO de erro de toda a API (v1 e v2). */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(name = "ErroResposta", description = "Corpo padrão de qualquer resposta de erro")
public record ErroResposta(
        @Schema(example = "2026-11-30T22:30:00-03:00") OffsetDateTime timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String erro,
        @Schema(description = "Código estável para tratamento por programa", example = "VALIDACAO") String codigo,
        @Schema(example = "Um ou mais campos são inválidos.") String mensagem,
        @Schema(description = "Como corrigir o problema", example = "Corrija os campos listados em 'campos' e reenvie.") String dica,
        @Schema(example = "/api/v2/tarefas") String caminho,
        @Schema(description = "Presente só em erros de validação") List<CampoInvalido> campos,
        @Schema(description = "Presente só em erro 500: informe este id ao suporte", example = "3f2a9c1e") String rastreio) {

    @Schema(name = "CampoInvalido")
    public record CampoInvalido(
            @Schema(example = "titulo") String campo,
            @Schema(example = "o título é obrigatório") String mensagem,
            @Schema(example = "") Object valorRejeitado) {
    }
}
