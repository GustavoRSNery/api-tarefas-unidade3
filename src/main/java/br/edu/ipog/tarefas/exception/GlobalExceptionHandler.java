package br.edu.ipog.tarefas.exception;

import br.edu.ipog.tarefas.dto.comum.ErroResposta;
import br.edu.ipog.tarefas.dto.comum.ErroResposta.CampoInvalido;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Tratamento CENTRALIZADO de erros: toda falha da API (v1 e v2) sai no mesmo formato
 * {@link ErroResposta}, com código estável, mensagem clara e dica de como corrigir.
 * Nenhum stack trace ou detalhe interno é enviado ao cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---------- Erros de negócio (lançados pelo service) ----------

    @ExceptionHandler(ValidacaoException.class)
    public ResponseEntity<ErroResposta> validacaoDeNegocio(ValidacaoException ex, HttpServletRequest req) {
        return montar(ex.getStatus(), ex.getCodigo(), "Um ou mais campos são inválidos.", ex.getDica(), req,
                List.of(new CampoInvalido(ex.getCampo(), ex.getMessage(), null)));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErroResposta> api(ApiException ex, HttpServletRequest req) {
        return montar(ex.getStatus(), ex.getCodigo(), ex.getMessage(), ex.getDica(), req, null);
    }

    // ---------- 400: corpo inválido ----------

    /** @Valid no @RequestBody: lista TODOS os campos com problema de uma vez. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> corpoInvalido(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new CampoInvalido(e.getField(), e.getDefaultMessage(), e.getRejectedValue()))
                .toList();
        return montar(HttpStatus.BAD_REQUEST, "VALIDACAO", "Um ou mais campos são inválidos.",
                "Corrija os campos listados em 'campos' e reenvie.", req, campos);
    }

    /** Restrições em @PathVariable / @RequestParam (ex.: id ≤ 0, tamanho > 100). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErroResposta> parametroInvalido(HandlerMethodValidationException ex, HttpServletRequest req) {
        List<CampoInvalido> campos = ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream().map(e -> new CampoInvalido(
                        r.getMethodParameter().getParameterName(), e.getDefaultMessage(), r.getArgument())))
                .toList();
        return montar(HttpStatus.BAD_REQUEST, "VALIDACAO", "Um ou mais parâmetros são inválidos.",
                "Corrija os parâmetros listados em 'campos'.", req, campos);
    }

    /** JSON malformado, tipo errado, enum desconhecido ou data em formato inválido. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResposta> corpoIlegivel(HttpMessageNotReadableException ex, HttpServletRequest req) {
        // a exceção do Jackson vem embrulhada; a causa mais profunda (ex.: DateTimeParseException) não tem o campo
        Throwable causa = ex.getCause();
        while (causa != null && !(causa instanceof MismatchedInputException) && causa.getCause() != causa) {
            causa = causa.getCause();
        }

        if (causa instanceof InvalidFormatException ife) {
            String campo = caminho(ife);
            Class<?> tipo = ife.getTargetType();
            String dica;
            if (tipo != null && tipo.isEnum()) {
                dica = "Valores aceitos para '" + campo + "': " + valoresDoEnum(tipo) + ".";
            } else if (tipo == LocalDate.class) {
                dica = "Use o formato yyyy-MM-dd, por exemplo 2026-12-15.";
            } else {
                dica = "Envie um valor do tipo esperado para '" + campo + "'.";
            }
            return montar(HttpStatus.BAD_REQUEST, "VALOR_INVALIDO",
                    "Valor '" + ife.getValue() + "' inválido para o campo '" + campo + "'.", dica, req,
                    List.of(new CampoInvalido(campo, "valor inválido", ife.getValue())));
        }
        if (causa instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
            String campo = caminho(mie);
            return montar(HttpStatus.BAD_REQUEST, "VALOR_INVALIDO",
                    "Tipo de valor incorreto para o campo '" + campo + "'.",
                    "Confira o tipo do campo na documentação (/swagger-ui.html).", req,
                    List.of(new CampoInvalido(campo, "tipo incorreto", null)));
        }
        return montar(HttpStatus.BAD_REQUEST, "JSON_INVALIDO",
                "O corpo da requisição está ausente ou não é um JSON válido.",
                "Envie um JSON bem formado, com aspas duplas e sem vírgula sobrando.", req, null);
    }

    // ---------- 400: parâmetros de URL ----------

    /** Ex.: GET /api/v1/tarefas/abc ou ?status=XYZ */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResposta> tipoDeParametro(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        Class<?> tipo = ex.getRequiredType();
        String dica = tipo != null && tipo.isEnum()
                ? "Valores aceitos: " + valoresDoEnum(tipo) + "."
                : "Esperado um valor do tipo " + (tipo == null ? "correto" : tipo.getSimpleName()) + ".";
        return montar(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO",
                "Valor '" + ex.getValue() + "' inválido para o parâmetro '" + ex.getName() + "'.", dica, req,
                List.of(new CampoInvalido(ex.getName(), "valor inválido", ex.getValue())));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResposta> parametroAusente(MissingServletRequestParameterException ex, HttpServletRequest req) {
        return montar(HttpStatus.BAD_REQUEST, "PARAMETRO_AUSENTE",
                "O parâmetro obrigatório '" + ex.getParameterName() + "' não foi enviado.",
                "Inclua '" + ex.getParameterName() + "' na query string.", req, null);
    }

    // ---------- 404 / 405 / 415 ----------

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResposta> rotaInexistente(NoResourceFoundException ex, HttpServletRequest req) {
        return montar(HttpStatus.NOT_FOUND, "ROTA_NAO_ENCONTRADA",
                "O caminho '" + req.getRequestURI() + "' não existe nesta API.",
                "Use /api/v1/tarefas ou /api/v2/tarefas. Lista completa em /swagger-ui.html.", req, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResposta> metodoNaoSuportado(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        String permitidos = ex.getSupportedHttpMethods() == null ? "" :
                ex.getSupportedHttpMethods().stream().map(Object::toString).collect(Collectors.joining(", "));
        ResponseEntity<ErroResposta> base = montar(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NAO_PERMITIDO",
                "O método " + ex.getMethod() + " não é aceito em '" + req.getRequestURI() + "'.",
                "Métodos aceitos neste caminho: " + permitidos + ".", req, null);
        return ResponseEntity.status(base.getStatusCode())
                .header(HttpHeaders.ALLOW, permitidos)
                .contentType(MediaType.APPLICATION_JSON)
                .body(base.getBody());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErroResposta> tipoDeMidia(HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
        return montar(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "TIPO_DE_MIDIA_NAO_SUPORTADO",
                "Content-Type '" + ex.getContentType() + "' não é suportado.",
                "Envie o cabeçalho Content-Type: application/json.", req, null);
    }

    // ---------- 500: rede de segurança ----------

    /** Qualquer erro não previsto: registra no log com um id e devolve só o id ao cliente. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResposta> inesperado(Exception ex, HttpServletRequest req) {
        String rastreio = UUID.randomUUID().toString().substring(0, 8);
        log.error("Erro inesperado [rastreio={}] em {} {}", rastreio, req.getMethod(), req.getRequestURI(), ex);
        ErroResposta corpo = new ErroResposta(OffsetDateTime.now(), 500,
                HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(), "ERRO_INTERNO",
                "Ocorreu um erro inesperado no servidor.",
                "Tente novamente. Se persistir, informe o código de rastreio ao suporte.",
                req.getRequestURI(), null, rastreio);
        return ResponseEntity.internalServerError().contentType(MediaType.APPLICATION_JSON).body(corpo);
    }

    // ---------- utilitários ----------

    private ResponseEntity<ErroResposta> montar(HttpStatus status, String codigo, String mensagem, String dica,
                                                HttpServletRequest req, List<CampoInvalido> campos) {
        ErroResposta corpo = new ErroResposta(OffsetDateTime.now(), status.value(), status.getReasonPhrase(),
                codigo, mensagem, dica, req.getRequestURI(), campos, null);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(corpo);
    }

    private static String caminho(JacksonException ex) {
        return ex.getPath().stream()
                .map(r -> r.getPropertyName() != null ? r.getPropertyName() : "[" + r.getIndex() + "]")
                .collect(Collectors.joining("."));
    }

    private static String valoresDoEnum(Class<?> tipo) {
        return Arrays.stream(tipo.getEnumConstants()).map(Object::toString).collect(Collectors.joining(", "));
    }
}
