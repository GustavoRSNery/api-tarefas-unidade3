package br.edu.ipog.tarefas.controller.v2;

import br.edu.ipog.tarefas.dto.comum.ErroResposta;
import br.edu.ipog.tarefas.dto.comum.PaginaResposta;
import br.edu.ipog.tarefas.dto.v2.StatusRequestV2;
import br.edu.ipog.tarefas.dto.v2.TarefaRequestV2;
import br.edu.ipog.tarefas.dto.v2.TarefaResponseV2;
import br.edu.ipog.tarefas.exception.ValidacaoException;
import br.edu.ipog.tarefas.mapper.TarefaMapper;
import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.service.TarefaService;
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
 * Versão 2 — evolução sem quebrar a v1:
 * prioridade, campo calculado "atrasada", listagem paginada com filtros/ordenação
 * e PATCH para trocar só o status.
 */
@RestController
@RequestMapping(path = "/api/v2/tarefas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tarefas v2", description = "Tarefas com prioridade, paginação, filtros e troca de status")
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
    @Operation(summary = "Lista tarefas com paginação, filtros e ordenação",
            description = "Exemplo: /api/v2/tarefas?status=PENDENTE&prioridade=ALTA&pagina=0&tamanho=5&ordenarPor=dataLimite&direcao=ASC")
    @ApiResponse(responseCode = "200", description = "Página de tarefas")
    @ApiResponse(responseCode = "400", description = "Filtro, página, tamanho ou ordenação inválidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public PaginaResposta<TarefaResponseV2> listar(
            @Parameter(description = "Filtra por status") @RequestParam(required = false) StatusTarefa status,
            @Parameter(description = "Filtra por prioridade") @RequestParam(required = false) Prioridade prioridade,
            @Parameter(description = "Página (começa em 0)", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "a página deve ser maior ou igual a 0") int pagina,
            @Parameter(description = "Itens por página (1 a 100)", example = "10")
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "o tamanho deve ser no mínimo 1")
            @Max(value = 100, message = "o tamanho deve ser no máximo 100") int tamanho,
            @Parameter(description = "Campo de ordenação: id, titulo, status, prioridade, dataLimite, criadaEm", example = "id")
            @RequestParam(defaultValue = "id") String ordenarPor,
            @Parameter(description = "ASC ou DESC", example = "ASC")
            @RequestParam(defaultValue = "ASC") Sort.Direction direcao) {

        if (!CAMPOS_ORDENAVEIS.contains(ordenarPor)) {
            throw new ValidacaoException("ordenarPor",
                    "não é possível ordenar por '" + ordenarPor + "'",
                    "Valores aceitos: " + String.join(", ", CAMPOS_ORDENAVEIS.stream().sorted().toList()) + ".");
        }
        PageRequest pageable = PageRequest.of(pagina, tamanho, Sort.by(direcao, ordenarPor));
        return PaginaResposta.de(service.buscar(status, prioridade, pageable), TarefaMapper::paraV2);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma tarefa pelo id")
    @ApiResponse(responseCode = "200", description = "Tarefa encontrada")
    @ApiResponse(responseCode = "400", description = "Id não numérico ou ≤ 0",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa não existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 buscar(@Parameter(example = "1") @PathVariable @Positive Long id) {
        return TarefaMapper.paraV2(service.buscarPorId(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Cria uma tarefa", description = "Retorna 201 e o cabeçalho Location.")
    @ApiResponse(responseCode = "201", description = "Criada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos, enum desconhecido, data no passado ou JSON malformado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Já existe tarefa em aberto com o mesmo título",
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
    @Operation(summary = "Atualiza uma tarefa (substituição completa)",
            description = "Se 'prioridade' vier nula, a prioridade atual é mantida.")
    @ApiResponse(responseCode = "200", description = "Atualizada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa não existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Título duplicado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 atualizar(@Parameter(example = "1") @PathVariable @Positive Long id,
                                      @Valid @RequestBody TarefaRequestV2 request) {
        return TarefaMapper.paraV2(service.atualizar(id, TarefaMapper.paraDados(request)));
    }

    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Troca só o status da tarefa", description = "Ex.: marcar como CONCLUIDA sem reenviar a tarefa inteira.")
    @ApiResponse(responseCode = "200", description = "Status alterado")
    @ApiResponse(responseCode = "400", description = "Status ausente ou desconhecido",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Tarefa não existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Tarefa já está nesse status",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public TarefaResponseV2 alterarStatus(@Parameter(example = "1") @PathVariable @Positive Long id,
                                          @Valid @RequestBody StatusRequestV2 request) {
        return TarefaMapper.paraV2(service.alterarStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma tarefa")
    @ApiResponse(responseCode = "204", description = "Excluída (sem corpo)")
    @ApiResponse(responseCode = "404", description = "Tarefa não existe",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<Void> excluir(@Parameter(example = "1") @PathVariable @Positive Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
