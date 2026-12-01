package br.edu.ipog.tarefas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacao gerada automaticamente (springdoc-openapi) a partir das anotacoes dos controladores.
 * Um grupo por versao: no Swagger UI aparece um seletor "v1" / "v2".
 *  - Swagger UI: /swagger-ui.html
 *  - JSON:       /v3/api-docs/v1  e  /v3/api-docs/v2
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiTarefas() {
        return new OpenAPI().info(new Info()
                .title("API de Tarefas Pessoais")
                .version("2.0.0")
                .contact(new Contact().name("Gustavo Nery"))
                .description("""
                        API RESTful para criar, listar, atualizar e excluir tarefas pessoais.

                        **Versionamento por URL**: `/api/v1/...` (contrato original, estavel) e
                        `/api/v2/...` (prioridade, paginacao, filtros e PATCH de status).
                        O caminho antigo `/api/tarefas` ainda responde como v1, com o cabecalho `Deprecation: true`.

                        **Erros**: toda falha devolve o mesmo corpo `ErroResposta`
                        (status, codigo estavel, mensagem, dica de correcao, campos invalidos).
                        """));
    }

    @Bean
    public GroupedOpenApi grupoV1() {
        return GroupedOpenApi.builder().group("v1").displayName("v1 — CRUD basico")
                .pathsToMatch("/api/v1/**").build();
    }

    @Bean
    public GroupedOpenApi grupoV2() {
        return GroupedOpenApi.builder().group("v2").displayName("v2 — prioridade, paginacao e status")
                .pathsToMatch("/api/v2/**").build();
    }
}
