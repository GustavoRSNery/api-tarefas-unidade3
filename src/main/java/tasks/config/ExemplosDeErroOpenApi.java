package tasks.config;

import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Completa a documentacao gerada pelo springdoc, em TODAS as operacoes e versoes:
 * <ul>
 *   <li>um exemplo real de corpo para cada codigo de erro declarado (400, 404, 409, 415, 500);</li>
 *   <li>o cabecalho {@code API-Version} em toda resposta e o {@code Location} nas respostas 201.</li>
 * </ul>
 * Fica num lugar so: os controladores declaram QUAIS codigos podem ocorrer, e esta classe mostra COMO eles sao.
 * Os exemplos sao os corpos que a API realmente devolve (conferidos em docs/evidencias-execucao.txt).
 */
@Component
public class ExemplosDeErroOpenApi implements GlobalOpenApiCustomizer {

    private static final String JSON = "application/json";

    private static final Map<String, Map<String, Example>> EXEMPLOS = Map.of(
            "400", ordenado(
                    exemplo("Campos invalidos", erro(400, "Bad Request", "VALIDACAO",
                            "Um ou mais campos sao invalidos.", "Corrija os campos listados em 'campos' e reenvie.",
                            List.of(campo("titulo", "o titulo e obrigatorio", ""),
                                    campo("descricao", "a descricao deve ter no maximo 500 caracteres", "xxxx...")))),
                    exemplo("Valor de enum desconhecido", erro(400, "Bad Request", "VALOR_INVALIDO",
                            "Valor 'URGENTE' invalido para o campo 'prioridade'.",
                            "Valores aceitos para 'prioridade': BAIXA, MEDIA, ALTA.",
                            List.of(campo("prioridade", "valor invalido", "URGENTE")))),
                    exemplo("Data em formato errado", erro(400, "Bad Request", "VALOR_INVALIDO",
                            "Valor '15/12/2026' invalido para o campo 'dataLimite'.",
                            "Use o formato yyyy-MM-dd, por exemplo 2026-12-15.",
                            List.of(campo("dataLimite", "valor invalido", "15/12/2026")))),
                    exemplo("JSON malformado", erro(400, "Bad Request", "JSON_INVALIDO",
                            "O corpo da requisicao esta ausente ou nao e um JSON valido.",
                            "Envie um JSON bem formado, com aspas duplas e sem virgula sobrando.", null)),
                    exemplo("Parametro de URL invalido", erro(400, "Bad Request", "PARAMETRO_INVALIDO",
                            "Valor 'abc' invalido para o parametro 'id'.", "Esperado um valor do tipo Long.",
                            List.of(campo("id", "valor invalido", "abc"))))),
            "404", ordenado(
                    exemplo("Tarefa inexistente", erro(404, "Not Found", "RECURSO_NAO_ENCONTRADO",
                            "Tarefa com id 999 nao foi encontrada.",
                            "Confira o id. Use GET na colecao para ver os ids existentes.", null))),
            "409", ordenado(
                    exemplo("Titulo duplicado", erro(409, "Conflict", "CONFLITO",
                            "Ja existe uma tarefa em aberto com o titulo 'Pagar contas'.",
                            "Use outro titulo, ou conclua/exclua a tarefa existente antes.", null)),
                    exemplo("Status repetido (PATCH)", erro(409, "Conflict", "CONFLITO",
                            "A tarefa 1 ja esta com o status CONCLUIDA.", "Envie um status diferente do atual.", null))),
            "415", ordenado(
                    exemplo("Content-Type errado", erro(415, "Unsupported Media Type", "TIPO_DE_MIDIA_NAO_SUPORTADO",
                            "Content-Type 'text/plain;charset=UTF-8' nao e suportado.",
                            "Envie o cabecalho Content-Type: application/json.", null))),
            "500", ordenado(
                    exemplo("Erro inesperado", Map.of(
                            "timestamp", "2026-11-30T22:08:51-03:00", "status", 500,
                            "erro", "Internal Server Error", "codigo", "ERRO_INTERNO",
                            "mensagem", "Ocorreu um erro inesperado no servidor.",
                            "dica", "Tente novamente. Se persistir, informe o codigo de rastreio ao suporte.",
                            "caminho", "/api/v2/tarefas", "rastreio", "3f2a9c1e"))));

    @Override
    public void customise(io.swagger.v3.oas.models.OpenAPI openApi) {
        if (openApi.getPaths() == null) {
            return;
        }
        Header versao = new Header()
                .description("Versao da API que atendeu a requisicao (1 ou 2)")
                .schema(new StringSchema()._enum(List.of("1", "2")));
        Header location = new Header()
                .description("URL da tarefa criada")
                .schema(new StringSchema().example("http://localhost:8080/api/v2/tarefas/1"));

        openApi.getPaths().values().forEach(path -> path.readOperations().forEach(op -> {
            if (op.getResponses() == null) {
                return;
            }
            op.getResponses().forEach((codigo, resposta) -> {
                resposta.addHeaderObject("API-Version", versao);
                if ("201".equals(codigo)) {
                    resposta.addHeaderObject("Location", location);
                }
                Map<String, Example> exemplos = EXEMPLOS.get(codigo);
                if (exemplos != null) {
                    aplicarExemplos(resposta, exemplos);
                }
            });
        }));
    }

    private static void aplicarExemplos(ApiResponse resposta, Map<String, Example> exemplos) {
        Content content = resposta.getContent();
        if (content == null || content.isEmpty()) {
            content = new Content().addMediaType(JSON,
                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErroResposta")));
            resposta.setContent(content);
        }
        content.values().forEach(media -> media.setExamples(new LinkedHashMap<>(exemplos)));
    }

    // ---------- construcao dos exemplos ----------

    @SafeVarargs
    private static Map<String, Example> ordenado(Map.Entry<String, Example>... entradas) {
        Map<String, Example> mapa = new LinkedHashMap<>();
        for (Map.Entry<String, Example> e : entradas) {
            mapa.put(e.getKey(), e.getValue());
        }
        return mapa;
    }

    private static Map.Entry<String, Example> exemplo(String resumo, Object valor) {
        return Map.entry(resumo, new Example().summary(resumo).value(valor));
    }

    private static Map<String, Object> erro(int status, String erro, String codigo, String mensagem, String dica,
                                            List<Map<String, Object>> campos) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", "2026-11-30T22:08:51-03:00");
        corpo.put("status", status);
        corpo.put("erro", erro);
        corpo.put("codigo", codigo);
        corpo.put("mensagem", mensagem);
        corpo.put("dica", dica);
        corpo.put("caminho", "/api/v2/tarefas");
        if (campos != null) {
            corpo.put("campos", campos);
        }
        return corpo;
    }

    private static Map<String, Object> campo(String nome, String mensagem, Object valor) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("campo", nome);
        c.put("mensagem", mensagem);
        c.put("valorRejeitado", valor);
        return c;
    }
}
