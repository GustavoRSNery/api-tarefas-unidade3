# API de Tarefas Pessoais — Unidade 3

API RESTful em **Spring Boot 4.2 / Java 21** para gerenciar tarefas pessoais.
Esta etapa acrescenta ao CRUD das unidades anteriores:

1. **estrutura de projeto** em pacotes separados por responsabilidade;
2. **versionamento da API** pela URL (`/api/v1`, `/api/v2`);
3. **tratamento de erros e exceções** centralizado, com respostas padronizadas;
4. **documentação automática** com OpenAPI 3 / Swagger UI (springdoc-openapi).

---

## Como executar

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

| O quê | Endereço |
|---|---|
| API v1 | `http://localhost:8080/api/v1/tarefas` |
| API v2 | `http://localhost:8080/api/v2/tarefas` |
| **Tela de teste** (HTML, lista/cria/edita/exclui, mostra cada requisição HTTP) | `http://localhost:8080/` |
| **Swagger UI** (documentação interativa, seletor v1/v2) | `http://localhost:8080/swagger-ui.html` |
| OpenAPI em JSON / YAML | `/v3/api-docs/v1`, `/v3/api-docs/v2` · `/v3/api-docs.yaml/v1`, `/v3/api-docs.yaml/v2` |

O banco é H2 em memória: os dados são recriados a cada execução.

### Tela básica

Uma página estática (`src/main/resources/static`: `index.html`, `app.css` e `app.js`, em HTML/CSS/JS puro), servida pelo próprio Spring em `/`:
- seletor **v1 / v2**;
- na v2: prioridade, filtros por status/prioridade, ordenação, paginação, botão **Concluir** (`PATCH /status`) e selo **ATRASADA**;
- erros da API aparecem na tela com código, mensagem, campos inválidos e **dica**;
- painel **HTTP** com cada requisição feita: método, URL, status, `API-Version` e corpos de ida e volta;
- todo dado entra na página via `textContent` (nunca `innerHTML`), e um teste JUnit garante isso.

**Documentação completa:** [`docs/API.md`](docs/API.md) traz cada endpoint com parâmetros, validações, cabeçalhos,
exemplo de resposta para **cada** código e `curl`. Cópias estáticas da especificação OpenAPI (JSON e YAML) ficam em [`docs/openapi/`](docs/openapi/).

## Esteira de testes (com ou sem Postman)

| Camada | O que roda | Precisa de |
|---|---|---|
| JUnit | 25 testes de ponta a ponta (`./mvnw verify`) | só Java 21 |
| Coleção Postman | 32 requisições / 104 asserções: v1, v2, todos os erros e a documentação ([`postman/`](postman/)) | Postman CLI **ou** Node.js (newman) |

```bash
./scripts/testes.sh                 # Linux / macOS / Git Bash
.\scripts\testes.ps1                # Windows PowerShell
./scripts/testes.sh --sem-postman   # só JUnit  (PowerShell: -SemPostman)
```

O script roda o JUnit, sobe a API e escolhe como rodar a coleção:
1. **Postman CLI instalado**: chama `postman login` e **você** faz login com a sua conta. O script não lê nem guarda credencial nenhuma. Depois roda `postman collection run`.
2. **Sem o CLI, mas com Node**: roda a coleção com o **newman**, sem precisar de conta.
3. **Sem os dois**: roda só o JUnit e avisa como instalar.

Ele também informa se encontrou o **app** do Postman instalado.
Para usar no app, basta importar `postman/api-tarefas.postman_collection.json` (ou o `docs/openapi/openapi-v2.yaml`) e clicar em *Run collection*.

**No GitHub:** [`.github/workflows/testes.yml`](.github/workflows/testes.yml) roda as duas camadas em todo push e pull request: JUnit e depois newman contra a API empacotada. Os relatórios ficam como artefatos da execução.

---

## 1. Estrutura do projeto

```
src/main/java/tasks
├── ApiTarefasApplication.java
├── config/          OpenApiConfig (Swagger, grupos v1/v2), ExemplosDeErroOpenApi (exemplo por código de erro),
│                    VersionamentoConfig (cabeçalhos de versão)
├── controller/
│   ├── v1/          TarefaControllerV1  → /api/v1/tarefas  (e o caminho antigo /api/tarefas)
│   └── v2/          TarefaControllerV2  → /api/v2/tarefas
├── dto/
│   ├── comum/       ErroResposta, PaginaResposta  (compartilhados pelas versões)
│   ├── v1/          TarefaRequestV1, TarefaResponseV1
│   └── v2/          TarefaRequestV2, TarefaResponseV2, StatusRequestV2
├── exception/       ApiException (base) + RecursoNaoEncontrado / RegraDeNegocio / Validacao
│                    GlobalExceptionHandler (@RestControllerAdvice)
├── mapper/          TarefaMapper  (DTO ⇄ entidade, por versão)
├── model/           Tarefa (@Entity), StatusTarefa, Prioridade
├── repository/      TarefaRepository (Spring Data JPA)
└── service/         TarefaService (regras de negócio), DadosTarefa
```

Fluxo de uma requisição: **controller → mapper → service → repository**.

- O **controller** só trata HTTP: rota, status de resposta, `@Valid`, cabeçalho `Location`.
- O **service** guarda as regras de negócio e é **um só para as duas versões**.
- A **entidade** nunca sai da API. Cada versão tem seus próprios DTOs, então mudar o banco não muda o contrato.
- Para acrescentar uma v3, basta criar `controller/v3` e `dto/v3`. Service, repositório e tratamento de erros continuam os mesmos.

---

## 2. Versionamento

**Estratégia escolhida: versão na URL** (`/api/v1/...`, `/api/v2/...`).
Ela é explícita, aparece em logs e no navegador, funciona com cache HTTP e é a mais simples de testar no Postman ou Insomnia.

| Versão | O que oferece | Situação |
|---|---|---|
| **v1** `/api/v1/tarefas` | CRUD das unidades 1 e 2 | Estável. O contrato é **congelado**: campos novos não entram aqui |
| **v2** `/api/v2/tarefas` | + `prioridade`, campo calculado `atrasada`, listagem **paginada** com **filtros** e **ordenação**, `PATCH /{id}/status` | Atual |
| sem versão `/api/tarefas` | Igual à v1 (caminho das unidades anteriores) | **Depreciado**, mas continua funcionando |

Como a evolução acontece sem quebrar quem já usa a API:

- A v1 não conhece `prioridade`. Uma tarefa criada pela v1 recebe `MEDIA`, e um `PUT` pela v1 **preserva** a prioridade que foi definida pela v2. Isso é coberto pelo teste `putDaV1NaoApagaPrioridadeDefinidaNaV2`.
- Toda resposta traz o cabeçalho `API-Version: 1` ou `API-Version: 2`.
- O caminho antigo responde com `Deprecation: true` e `Link: </api/v1/tarefas>; rel="successor-version"`, avisando o cliente que deve migrar sem quebrar nada.

---

## 3. Endpoints

### v1 — `/api/v1/tarefas`

| Método | Rota | Corpo | Sucesso | Erros possíveis |
|---|---|---|---|---|
| GET | `/api/v1/tarefas` | — | **200** lista | 500 |
| GET | `/api/v1/tarefas/{id}` | — | **200** tarefa | 400 (id inválido), 404 |
| POST | `/api/v1/tarefas` | `TarefaRequestV1` | **201** + `Location` | 400, 409, 415 |
| PUT | `/api/v1/tarefas/{id}` | `TarefaRequestV1` | **200** tarefa | 400, 404, 409, 415 |
| DELETE | `/api/v1/tarefas/{id}` | — | **204** sem corpo | 400, 404 |

### v2 — `/api/v2/tarefas`

| Método | Rota | Corpo | Sucesso | Erros possíveis |
|---|---|---|---|---|
| GET | `/api/v2/tarefas` | — | **200** página | 400 (filtro, página ou ordenação inválidos) |
| GET | `/api/v2/tarefas/{id}` | — | **200** tarefa | 400, 404 |
| POST | `/api/v2/tarefas` | `TarefaRequestV2` | **201** + `Location` | 400, 409, 415 |
| PUT | `/api/v2/tarefas/{id}` | `TarefaRequestV2` | **200** tarefa | 400, 404, 409, 415 |
| PATCH | `/api/v2/tarefas/{id}/status` | `{"status": "..."}` | **200** tarefa | 400, 404, 409 (já está nesse status) |
| DELETE | `/api/v2/tarefas/{id}` | — | **204** sem corpo | 400, 404 |

**Parâmetros de consulta do `GET /api/v2/tarefas`** (todos opcionais):

| Parâmetro | Valores | Padrão |
|---|---|---|
| `status` | `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA` | todos |
| `prioridade` | `BAIXA`, `MEDIA`, `ALTA` | todas |
| `pagina` | ≥ 0 | 0 |
| `tamanho` | 1 a 100 | 10 |
| `ordenarPor` | `id`, `titulo`, `status`, `prioridade`, `dataLimite`, `criadaEm` | `id` |
| `direcao` | `ASC`, `DESC` | `ASC` |

### Campos do corpo

| Campo | Tipo | Regras |
|---|---|---|
| `titulo` | texto | **obrigatório**, de 3 a 100 caracteres. Não pode repetir o título de outra tarefa **em aberto** (sem diferenciar maiúsculas), senão retorna 409 |
| `descricao` | texto | opcional, até 500 caracteres |
| `status` | enum | opcional: `PENDENTE` (padrão), `EM_ANDAMENTO`, `CONCLUIDA` |
| `prioridade` *(só v2)* | enum | opcional: `BAIXA`, `MEDIA` (padrão), `ALTA`. No PUT, se vier nulo, mantém a prioridade atual |
| `dataLimite` | data `yyyy-MM-dd` | opcional. Na criação não pode estar no passado |

### Exemplos

**Criar (v2):**
```http
POST /api/v2/tarefas
Content-Type: application/json

{ "titulo": "Entregar unidade 3", "descricao": "Versionamento, erros e Swagger",
  "prioridade": "ALTA", "dataLimite": "2026-12-15" }
```
```http
HTTP/1.1 201
Location: http://localhost:8080/api/v2/tarefas/1
API-Version: 2

{ "id": 1, "titulo": "Entregar unidade 3", "descricao": "Versionamento, erros e Swagger",
  "status": "PENDENTE", "prioridade": "ALTA", "dataLimite": "2026-12-15", "atrasada": false,
  "criadaEm": "2026-11-30T22:08:50.78", "atualizadaEm": "2026-11-30T22:08:50.78" }
```

**Listar com filtro e paginação (v2):**
```http
GET /api/v2/tarefas?prioridade=ALTA&tamanho=5&ordenarPor=dataLimite&direcao=ASC
```
```json
{ "conteudo": [ { "id": 1, "titulo": "Entregar unidade 3", "...": "..." } ],
  "pagina": 0, "tamanho": 5, "totalElementos": 1, "totalPaginas": 1, "ultima": true }
```

**Concluir só pelo status (v2):**
```http
PATCH /api/v2/tarefas/1/status
Content-Type: application/json

{ "status": "CONCLUIDA" }
```

Todas as requisições de sucesso e de erro, com as respostas **reais** (cabeçalhos e corpo) capturadas com a API rodando, estão em [`docs/evidencias-execucao.txt`](docs/evidencias-execucao.txt).

---

## 4. Tratamento de erros

As mensagens da API são escritas sem acento, para evitar problemas de codificação em clientes e terminais.

Toda falha, em qualquer versão, devolve o **mesmo formato** (`ErroResposta`), montado em um único lugar: `exception/GlobalExceptionHandler`.

```json
{
  "timestamp": "2026-11-30T22:08:51-03:00",
  "status": 400,
  "erro": "Bad Request",
  "codigo": "VALOR_INVALIDO",
  "mensagem": "Valor 'URGENTE' invalido para o campo 'prioridade'.",
  "dica": "Valores aceitos para 'prioridade': BAIXA, MEDIA, ALTA.",
  "caminho": "/api/v2/tarefas",
  "campos": [ { "campo": "prioridade", "mensagem": "valor invalido", "valorRejeitado": "URGENTE" } ]
}
```

- `codigo` é **estável**, para o cliente tratar o erro por programa sem depender do texto.
- `dica` diz **como corrigir**.
- `campos` aparece em erros de validação e lista **todos** os campos com problema de uma vez.
- Stack trace e mensagens internas **nunca** são enviados. Um erro 500 devolve só um código de `rastreio`, que aparece também no log do servidor.

| HTTP | `codigo` | Quando acontece |
|---|---|---|
| 400 | `VALIDACAO` | Campo obrigatório vazio, tamanho excedido, data no passado, id ≤ 0, `tamanho` > 100, `ordenarPor` desconhecido |
| 400 | `VALOR_INVALIDO` | Enum desconhecido (a dica lista os valores aceitos) ou data fora do formato `yyyy-MM-dd` |
| 400 | `JSON_INVALIDO` | Corpo ausente ou JSON malformado |
| 400 | `PARAMETRO_INVALIDO` | Id não numérico (`/tarefas/abc`) ou `?status=XYZ` |
| 404 | `RECURSO_NAO_ENCONTRADO` | Tarefa com o id informado não existe |
| 404 | `ROTA_NAO_ENCONTRADA` | Caminho inexistente (ex.: `/api/v3/tarefas`) |
| 405 | `METODO_NAO_PERMITIDO` | Método não aceito na rota (responde com o cabeçalho `Allow`) |
| 409 | `CONFLITO` | Título duplicado em aberto, ou tarefa que já está no status pedido |
| 415 | `TIPO_DE_MIDIA_NAO_SUPORTADO` | `Content-Type` diferente de `application/json` |
| 500 | `ERRO_INTERNO` | Erro inesperado (devolve só o código de `rastreio`) |

As exceções de negócio herdam de `ApiException`, que carrega o status HTTP, o código e a dica.
O service só lança a exceção (`throw new RecursoNaoEncontradoException("Tarefa", id)`), e o handler cuida da formatação.

---

## 5. Documentação (OpenAPI / Swagger)

- A documentação é **gerada a partir do código** pelo `springdoc-openapi`, então não fica desatualizada.
- Os controladores usam `@Tag`, `@Operation`, `@Parameter` e `@ApiResponse` (com o schema `ErroResposta`). Os DTOs usam `@Schema` com exemplos.
- No **Swagger UI** (`/swagger-ui.html`) há um seletor **v1 / v2**, porque cada versão é um `GroupedOpenApi` separado.
- Os arquivos estáticos [`docs/openapi/openapi-v1.json`](docs/openapi/openapi-v1.json) e [`openapi-v2.json`](docs/openapi/openapi-v2.json) podem ser importados direto no **Postman** ou no **Insomnia** (Import → OpenAPI).

---

## 6. Testes

`src/test/java/.../controller/TarefaApiTest.java` traz 24 testes de ponta a ponta (HTTP → controller → service → banco H2), organizados em grupos `@Nested`:

- **V1**: CRUD completo; PUT da v1 preserva a prioridade da v2; caminho antigo com `Deprecation`.
- **V2**: prioridade e `atrasada`; padrão `MEDIA`; paginação, filtro e ordenação; PATCH de status e conflito.
- **Erros**: um teste para cada linha da tabela de erros acima (400, 404, 405, 409, 415).
- **Documentação**: `/v3/api-docs/v1` só contém a v1, `/v3/api-docs/v2` contém o PATCH e o schema `ErroResposta`, e o Swagger UI responde.

Resultado: `./mvnw test` → **25 testes, 0 falhas** (24 da API e da tela + 1 de carga do contexto). A coleção Postman soma mais 104 asserções.

---

## Onde cada item do enunciado está no código

| Item da unidade | Evidência |
|---|---|
| 1. Estruturação em pacotes | Árvore da seção 1: `config`, `controller/v1`, `controller/v2`, `dto/{comum,v1,v2}`, `exception`, `mapper`, `model`, `repository`, `service` |
| 2. Versionamento | `controller/v1/TarefaControllerV1`, `controller/v2/TarefaControllerV2`, `config/VersionamentoConfig` (cabeçalhos `API-Version` e `Deprecation`) |
| 3. Erros e exceções | `exception/GlobalExceptionHandler`, `exception/ApiException` e subclasses, `dto/comum/ErroResposta` |
| 4. Documentação com Swagger/OpenAPI | `config/OpenApiConfig`, anotações nos controladores e DTOs, `docs/openapi/*.json`, este README |
| Testes | `TarefaApiTest` (24 testes JUnit), coleção Postman (`postman/`), esteira `scripts/testes.*` + GitHub Actions, `docs/evidencias-execucao.txt` (requisições reais) |
