package br.edu.ipog.tarefas.dto.comum;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Envelope de paginacao da v2 — estavel, nao expoe a classe Page do Spring. */
@Schema(name = "PaginaResposta")
public record PaginaResposta<T>(
        List<T> conteudo,
        @Schema(example = "0") int pagina,
        @Schema(example = "10") int tamanho,
        @Schema(example = "42") long totalElementos,
        @Schema(example = "5") int totalPaginas,
        @Schema(example = "false") boolean ultima) {

    public static <E, T> PaginaResposta<T> de(Page<E> page, Function<E, T> conversor) {
        return new PaginaResposta<>(
                page.getContent().stream().map(conversor).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
