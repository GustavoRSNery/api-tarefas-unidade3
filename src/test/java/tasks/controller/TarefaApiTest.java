package tasks.controller;

import tasks.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes de ponta a ponta (HTTP → controller → service → H2) das duas versoes e dos erros. */
@SpringBootTest
class TarefaApiTest {

    @Autowired WebApplicationContext contexto;
    @Autowired TarefaRepository repositorio;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        repositorio.deleteAll();
    }

    private long criar(String versao, String json) throws Exception {
        MvcResult r = mvc.perform(post("/api/" + versao + "/tarefas")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(r.getResponse().getContentAsString());
        m.find();
        return Long.parseLong(m.group(1));
    }

    private static String amanha() {
        return LocalDate.now().plusDays(1).toString();
    }

    @Nested
    class V1 {

        @Test
        void crudCompleto() throws Exception {
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"  Estudar Spring  \",\"dataLimite\":\"" + amanha() + "\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", containsString("/api/v1/tarefas/")))
                    .andExpect(header().string("API-Version", "1"))
                    .andExpect(jsonPath("$.titulo").value("Estudar Spring"))
                    .andExpect(jsonPath("$.status").value("PENDENTE"))
                    .andExpect(jsonPath("$.prioridade").doesNotExist()); // contrato v1 congelado

            long id = repositorio.findAll().getFirst().getId();

            mvc.perform(get("/api/v1/tarefas")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
            mvc.perform(get("/api/v1/tarefas/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));

            mvc.perform(put("/api/v1/tarefas/" + id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Estudar Spring Boot\",\"status\":\"EM_ANDAMENTO\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

            mvc.perform(delete("/api/v1/tarefas/" + id)).andExpect(status().isNoContent());
            mvc.perform(get("/api/v1/tarefas/" + id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        }

        @Test
        void putDaV1NaoApagaPrioridadeDefinidaNaV2() throws Exception {
            long id = criar("v2", "{\"titulo\":\"Urgente\",\"prioridade\":\"ALTA\"}");
            mvc.perform(put("/api/v1/tarefas/" + id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Urgente editada\"}"))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/v2/tarefas/" + id)).andExpect(jsonPath("$.prioridade").value("ALTA"));
        }

        @Test
        void caminhoAntigoSemVersaoFuncionaMasAvisaDepreciacao() throws Exception {
            mvc.perform(get("/api/tarefas"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Deprecation", "true"))
                    .andExpect(header().string("Link", containsString("/api/v1/tarefas")));
        }
    }

    @Nested
    class V2 {

        @Test
        void criaComPrioridadeECampoAtrasada() throws Exception {
            mvc.perform(post("/api/v2/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Entregar unidade 3\",\"prioridade\":\"ALTA\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("API-Version", "2"))
                    .andExpect(jsonPath("$.prioridade").value("ALTA"))
                    .andExpect(jsonPath("$.atrasada").value(false));
        }

        @Test
        void prioridadePadraoEhMedia() throws Exception {
            long id = criar("v1", "{\"titulo\":\"Criada pela v1\"}");
            mvc.perform(get("/api/v2/tarefas/" + id)).andExpect(jsonPath("$.prioridade").value("MEDIA"));
        }

        @Test
        void listagemPaginadaComFiltroEOrdenacao() throws Exception {
            criar("v2", "{\"titulo\":\"Acao 1\",\"prioridade\":\"ALTA\"}");
            criar("v2", "{\"titulo\":\"Acao 2\",\"prioridade\":\"BAIXA\"}");
            criar("v2", "{\"titulo\":\"Acao 3\",\"prioridade\":\"ALTA\"}");

            mvc.perform(get("/api/v2/tarefas?prioridade=ALTA&tamanho=1&ordenarPor=titulo&direcao=DESC"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.conteudo", hasSize(1)))
                    .andExpect(jsonPath("$.conteudo[0].titulo").value("Acao 3"))
                    .andExpect(jsonPath("$.totalElementos").value(2))
                    .andExpect(jsonPath("$.totalPaginas").value(2));
        }

        @Test
        void patchDeStatus() throws Exception {
            long id = criar("v2", "{\"titulo\":\"Ler capitulo\"}");
            mvc.perform(patch("/api/v2/tarefas/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"CONCLUIDA\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CONCLUIDA"));
            mvc.perform(patch("/api/v2/tarefas/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"CONCLUIDA\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("CONFLITO"));
        }

        @Test
        void ordenacaoPorCampoInexistente() throws Exception {
            mvc.perform(get("/api/v2/tarefas?ordenarPor=senha"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos[0].campo").value("ordenarPor"))
                    .andExpect(jsonPath("$.dica", containsString("dataLimite")));
        }

        @Test
        void tamanhoDePaginaForaDoLimite() throws Exception {
            mvc.perform(get("/api/v2/tarefas?tamanho=500"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath("$.campos[0].campo").value("tamanho"));
        }
    }

    @Nested
    class Erros {

        @Test
        void camposInvalidosListaTodos() throws Exception {
            mvc.perform(post("/api/v2/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"\",\"descricao\":\"" + "x".repeat(501) + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath("$.caminho").value("/api/v2/tarefas"))
                    .andExpect(jsonPath("$.dica").exists())
                    .andExpect(jsonPath("$.campos[?(@.campo=='titulo')]").exists())
                    .andExpect(jsonPath("$.campos[?(@.campo=='descricao')]").exists())
                    .andExpect(jsonPath("$.campos[?(@.campo=='descricao')].valorRejeitado",
                            org.hamcrest.Matchers.contains(containsString("(501 caracteres)"))));
        }

        @Test
        void enumDesconhecidoMostraValoresAceitos() throws Exception {
            mvc.perform(post("/api/v2/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Teste\",\"prioridade\":\"URGENTISSIMA\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALOR_INVALIDO"))
                    .andExpect(jsonPath("$.dica", containsString("BAIXA, MEDIA, ALTA")));
        }

        @Test
        void dataEmFormatoErradoExplicaOFormato() throws Exception {
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Teste\",\"dataLimite\":\"15/12/2026\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.dica", containsString("yyyy-MM-dd")));
        }

        @Test
        void dataNoPassadoNaCriacao() throws Exception {
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Teste\",\"dataLimite\":\"2020-01-01\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos[0].campo").value("dataLimite"));
        }

        @Test
        void jsonMalformado() throws Exception {
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.APPLICATION_JSON).content("{\"titulo\": "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("JSON_INVALIDO"));
        }

        @Test
        void tituloDuplicadoEmAberto() throws Exception {
            criar("v1", "{\"titulo\":\"Pagar contas\"}");
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"PAGAR CONTAS\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensagem", containsString("PAGAR CONTAS")));
            // depois de concluida, o titulo fica livre de novo
            long id = repositorio.findAll().getFirst().getId();
            mvc.perform(patch("/api/v2/tarefas/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"CONCLUIDA\"}")).andExpect(status().isOk());
            criar("v1", "{\"titulo\":\"PAGAR CONTAS\"}");
        }

        @Test
        void idNaoNumericoEIdNegativo() throws Exception {
            mvc.perform(get("/api/v1/tarefas/abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
            mvc.perform(get("/api/v1/tarefas/-5"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath("$.campos[0].mensagem").value("o id deve ser maior que zero"));
        }

        @Test
        void inexistenteEmPutEDelete() throws Exception {
            mvc.perform(put("/api/v2/tarefas/999").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Qualquer\"}"))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/v2/tarefas/999")).andExpect(status().isNotFound());
        }

        @Test
        void metodoNaoPermitido() throws Exception {
            mvc.perform(delete("/api/v1/tarefas"))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(header().exists("Allow"))
                    .andExpect(jsonPath("$.codigo").value("METODO_NAO_PERMITIDO"));
        }

        @Test
        void contentTypeNaoSuportado() throws Exception {
            mvc.perform(post("/api/v1/tarefas").contentType(MediaType.TEXT_PLAIN).content("oi"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.codigo").value("TIPO_DE_MIDIA_NAO_SUPORTADO"));
        }

        @Test
        void rotaInexistente() throws Exception {
            mvc.perform(get("/api/v3/tarefas"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("ROTA_NAO_ENCONTRADA"));
        }
    }

    @Nested
    class Tela {

        @Test
        void paginaInicialEArquivosEstaticosSaoServidos() throws Exception {
            mvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                            .string(containsString("<script src=\"app.js\">")));
            mvc.perform(get("/app.css")).andExpect(status().isOk());
            mvc.perform(get("/app.js"))
                    .andExpect(status().isOk())
                    // regra de seguranca da tela: dado da API nunca entra via innerHTML
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                            .string(org.hamcrest.Matchers.not(containsString(".innerHTML"))));
        }
    }

    @Nested
    class Documentacao {

        @Test
        void openApiPorVersao() throws Exception {
            mvc.perform(get("/v3/api-docs/v1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.paths['/api/v1/tarefas']").exists())
                    .andExpect(jsonPath("$.paths['/api/v2/tarefas']").doesNotExist());
            mvc.perform(get("/v3/api-docs/v2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.paths['/api/v2/tarefas/{id}/status'].patch").exists())
                    .andExpect(jsonPath("$.components.schemas.ErroResposta").exists());
        }

        @Test
        void cadaCodigoDeErroTemExemploECabecalhos() throws Exception {
            String post = "$.paths['/api/v2/tarefas'].post.responses";
            mvc.perform(get("/v3/api-docs/v2"))
                    .andExpect(jsonPath(post + "['400'].content['application/json'].examples['Campos invalidos'].value.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath(post + "['409'].content['application/json'].examples['Titulo duplicado']").exists())
                    .andExpect(jsonPath(post + "['415'].content['application/json'].examples").exists())
                    .andExpect(jsonPath(post + "['500'].content['application/json'].examples['Erro inesperado'].value.rastreio").exists())
                    .andExpect(jsonPath(post + "['201'].headers['Location']").exists())
                    .andExpect(jsonPath(post + "['201'].headers['API-Version']").exists())
                    .andExpect(jsonPath("$.paths['/api/v2/tarefas/{id}'].get.responses['404'].content['application/json'].examples['Tarefa inexistente']").exists());
        }

        @Test
        void swaggerUi() throws Exception {
            mvc.perform(get("/swagger-ui.html")).andExpect(header().string("Location", endsWith("swagger-ui/index.html")));
        }
    }
}
