package tasks.controller.v2;

import tasks.dto.comum.ErroResposta;
import tasks.dto.comum.PaginaResposta;
import tasks.dto.v2.StatusRequestV2;
import tasks.dto.v2.TarefaRequestV2;
import tasks.dto.v2.TarefaResponseV2;
import tasks.exception.ValidacaoException;
import tasks.mapper.TarefaMapper;
import tasks.model.Prioridade;
import tasks.model.StatusTarefa;
import tasks.service.TarefaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;

/**
 * Versao 2 — evolucao sem quebrar a v1:
 * prioridade, campo calculado "atrasada", listagem paginada com filtros/ordenacao
 * e PATCH para trocar so o status.
 */
@RestController
@RequestMapping(path = "/api/v2/tarefas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tarefas v2", description = "Tarefas com prioridade, paginacao, filtros e troca de status")
@ApiResponse(responseCode = "500", description = "Erro inesperado no servidor",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class TarefaControllerV2 {

    private static final Set<String> CAMPOS_ORDENAVEIS =
            Set.of("id", "titulo", "status", "prioridade", "dataLimite", "criadaEm");

    private final TarefaService service;

    public TarefaControllerV2(TarefaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista tarefas com paginacao, filtros e ordenacao",
            description = "Exemplo: /api/v2/tarefas?status=PENDENTE&prioridade=ALTA&pagina=0&tamanho=5&ordenarPor=dataLimite&direcao=ASC")
    @ApiResponse(responseCode = "200", description = "Pagina de tarefas")
    @ApiResponse(responseCode = "400", description = "Filtro, pagina, tamanho ou ordenacao invalidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public PaginaResposta<TarefaResponseV2> listar(
            @Parameter(description = "Filtra por status") @RequestParam(required = false) StatusTarefa status,
            @Parameter(description = "Filtra por prioridade") @RequestParam(required = false) Prioridade prioridade,
            @Parameter(description = "Pagina (comeca em 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "a pagina deve ser maior ou igual a 0") int pagina,
            @Parameter(description = "Itens por pagina (1 a 100)", example = "10")
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "o tamanho deve ser no minimo 1")
            @Max(value = 100, message = "o tamanho deve ser no maximo 100") int tamanho,
            @Parameter(description = "Campo de ordenacao: id, titulo, status, prioridade, dataLimite, criadaEm", example = "id")
            @RequestParam(defaultValue = "id") String ordenarPor,
            @Parameter(description = "ASC ou DESC", example = "ASC")
            @RequestParam(defaultValue = "ASC") Sort.Direction direcao) {

        if (!CAMPOS_ORDENAVEIS.contains(ordenarPor)) {
            throw new ValidacaoException("ordenarPor",
                    "nao e possivel ordenar por '" + ordenarPor + "'",
                    "Valores aceitos: " + String.join(", ", CAMPOS_ORDENAVEIS.stream().sorted().toList()) + ".");
        }
        PageRequest pageable = PageRequest.of(pagina, tamanho, Sort.by(direcao, ordenarPor));
        return PaginaResposta.de(service.buscar(status, prioridade, pageable), TarefaMapper::paraV2);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma tarefa pelo id")
    @ApiResponse(responseCode = "200", description = "Tarefa encontrada")
    @ApiResponse(responseCode = "400", description = "Id nao numerico ou ≤ 0",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 buscar(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id) {
        return TarefaMapper.paraV2(service.buscarPorId(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Cria uma tarefa", description = "Retorna 201 e o cabecalho Location.")
    @ApiResponse(responseCode = "201", description = "Criada")
    @ApiResponse(responseCode = "400", description = "Campos invalidos, enum desconhecido, data no passado ou JSON malformado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Ja existe tarefa em aberto com o mesmo titulo",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "415", description = "Content-Type diferente de application/json",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<TarefaResponseV2> criar(@Valid @RequestBody TarefaRequestV2 request) {
        TarefaResponseV2 criada = TarefaMapper.paraV2(service.criar(TarefaMapper.paraDados(request)));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Atualiza uma tarefa (substituicao completa)",
            description = "Se 'prioridade' vier nula, a prioridade atual e mantida.")
    @ApiResponse(responseCode = "200", description = "Atualizada")
    @ApiResponse(responseCode = "400", description = "Campos invalidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Titulo duplicado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 atualizar(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id,
                                      @Valid @RequestBody TarefaRequestV2 request) {
        return TarefaMapper.paraV2(service.atualizar(id, TarefaMapper.paraDados(request)));
    }

    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Troca so o status da tarefa", description = "Ex.: marcar como CONCLUIDA sem reenviar a tarefa inteira.")
    @ApiResponse(responseCode = "200", description = "Status alterado")
    @ApiResponse(responseCode = "400", description = "Status ausente ou desconhecido",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa nao existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Tarefa ja esta nesse status",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 alterarStatus(@Parameter(example = "1") @PathVariable @Positive(message = "o id deve ser maior que zero") Long id,
                                          @Valid @RequestBody StatusRequestV2 request) {
        return TarefaMapper.paraV2(service.alterarStatus(id, request.status()));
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
