package tasks.controller.v1;

import tasks.dto.comum.ErroResposta;
import tasks.dto.v1.TarefaRequestV1;
import tasks.dto.v1.TarefaResponseV1;
import tasks.mapper.TarefaMapper;
import tasks.service.TarefaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Versao 1 — contrato das unidades 1 e 2 (CRUD simples).
 * Tambem responde em /api/tarefas (caminho antigo, sem versao), marcado como depreciado
 * pelo {@link tasks.config.VersionamentoConfig}.
 */
@RestController
@RequestMapping(path = {"/api/v1/tarefas", "/api/tarefas"}, produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tarefas v1", description = "CRUD basico de tarefas (contrato original, estavel)")
@ApiResponse(responseCode = "500", description = "Erro inesperado no servidor",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class TarefaControllerV1 {

    private final TarefaService service;

    public TarefaControllerV1(TarefaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista todas as tarefas", description = "Retorna todas as tarefas, ordenadas por id.")
    @ApiResponse(responseCode = "200", description = "Lista (pode ser vazia)")
    public List<TarefaResponseV1> listar() {
        return service.listarTodas().stream().map(TarefaMapper::paraV1).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma tarefa pelo id")
    @ApiResponse(responseCode = "200", description = "Tarefa encontrada")
    @ApiResponse(responseCode = "400", description = "Id nao numerico ou ≤ 0",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV1 buscar(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id) {
        return TarefaMapper.paraV1(service.buscarPorId(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Cria uma tarefa", description = "Retorna 201 com o cabecalho Location apontando para a nova tarefa.")
    @ApiResponse(responseCode = "201", description = "Criada")
    @ApiResponse(responseCode = "400", description = "Campos invalidos ou JSON malformado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Ja existe tarefa em aberto com o mesmo titulo",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "415", description = "Content-Type diferente de application/json",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<TarefaResponseV1> criar(@Valid @RequestBody TarefaRequestV1 request) {
        TarefaResponseV1 criada = TarefaMapper.paraV1(service.criar(TarefaMapper.paraDados(request)));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Atualiza uma tarefa (substituicao completa)",
            description = "Substitui titulo, descricao, status e data limite. A prioridade (campo da v2) e preservada.")
    @ApiResponse(responseCode = "200", description = "Atualizada")
    @ApiResponse(responseCode = "400", description = "Campos invalidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Titulo duplicado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV1 atualizar(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id,
                                      @Valid @RequestBody TarefaRequestV1 request) {
        return TarefaMapper.paraV1(service.atualizar(id, TarefaMapper.paraDados(request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma tarefa")
    @ApiResponse(responseCode = "204", description = "Excluida (sem corpo)")
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<Void> excluir(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
