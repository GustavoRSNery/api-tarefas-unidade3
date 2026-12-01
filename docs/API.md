# Referência da API de Tarefas Pessoais

Referência completa de todos os endpoints, nas versões **v1** e **v2**: parâmetros, corpo, validações,
cabeçalhos, **todos** os códigos de resposta com exemplo real, e um `curl` de cada operação.

> **Fonte da verdade executável:** a especificação OpenAPI gerada pelo próprio código.
> Com a API rodando, abra `http://localhost:8080/swagger-ui.html` (seletor v1/v2).
> Cópias estáticas: [`openapi/openapi-v1.yaml`](openapi/openapi-v1.yaml), [`openapi/openapi-v2.yaml`](openapi/openapi-v2.yaml)
> (e as versões `.json`). Todos os exemplos de resposta abaixo foram capturados com a API rodando.

## Sumário

- [Convenções gerais](#convenções-gerais)
- [Modelo de dados](#modelo-de-dados)
- [Versionamento](#versionamento)
- [Formato de erro](#formato-de-erro)
- [v1 — `/api/v1/tarefas`](#v1--apiv1tarefas)
  - [GET /api/v1/tarefas](#get-apiv1tarefas) · [GET /api/v1/tarefas/{id}](#get-apiv1tarefasid) · [POST /api/v1/tarefas](#post-apiv1tarefas) · [PUT /api/v1/tarefas/{id}](#put-apiv1tarefasid) · [DELETE /api/v1/tarefas/{id}](#delete-apiv1tarefasid)
- [v2 — `/api/v2/tarefas`](#v2--apiv2tarefas)
  - [GET /api/v2/tarefas](#get-apiv2tarefas) · [GET /api/v2/tarefas/{id}](#get-apiv2tarefasid) · [POST /api/v2/tarefas](#post-apiv2tarefas) · [PUT /api/v2/tarefas/{id}](#put-apiv2tarefasid) · [PATCH /api/v2/tarefas/{id}/status](#patch-apiv2tarefasidstatus) · [DELETE /api/v2/tarefas/{id}](#delete-apiv2tarefasid)
- [Erros que valem para qualquer rota](#erros-que-valem-para-qualquer-rota)
- [Matriz endpoint × código de resposta](#matriz-endpoint--código-de-resposta)
- [Endpoints de documentação](#endpoints-de-documentação)

---

## Convenções gerais

| Item | Valor |
|---|---|
| URL base (local) | `http://localhost:8080` |
| Formato | JSON (`application/json`, UTF-8) em requisição e resposta |
| `Content-Type` obrigatório | `application/json` em `POST`, `PUT` e `PATCH` (senão **415**) |
| Datas | `yyyy-MM-dd` (ex.: `2026-12-15`) |
| Data e hora | ISO-8601 sem fuso (`2026-11-30T22:23:19.31`) para `criadaEm`/`atualizadaEm`; com fuso no `timestamp` dos erros |
| Ids | inteiros positivos gerados pelo servidor |
| Autenticação | nenhuma (API de estudo; roda local) |
| Textos | as mensagens da API são escritas sem acento |

**Cabeçalhos de resposta**

| Cabeçalho | Quando | Exemplo |
|---|---|---|
| `API-Version` | toda resposta de `/api/**` | `API-Version: 2` |
| `Location` | `201 Created` | `Location: http://localhost:8080/api/v2/tarefas/2` |
| `Allow` | `405 Method Not Allowed` | `Allow: POST, GET` |
| `Deprecation` e `Link` | só no caminho antigo `/api/tarefas` | `Deprecation: true` · `Link: </api/v1/tarefas>; rel="successor-version"` |

---

## Modelo de dados

### Tarefa (resposta)

| Campo | Tipo | v1 | v2 | Descrição |
|---|---|:-:|:-:|---|
| `id` | inteiro | ✔ | ✔ | Identificador gerado pelo servidor |
| `titulo` | texto | ✔ | ✔ | Título, sem espaços nas pontas |
| `descricao` | texto \| `null` | ✔ | ✔ | Descrição livre |
| `status` | enum | ✔ | ✔ | `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA` |
| `prioridade` | enum | — | ✔ | `BAIXA`, `MEDIA`, `ALTA` |
| `dataLimite` | data \| `null` | ✔ | ✔ | Prazo |
| `atrasada` | booleano | — | ✔ | **Calculado**: `true` se `dataLimite` já passou e a tarefa não está `CONCLUIDA` |
| `criadaEm` | data e hora | ✔ | ✔ | Preenchido pelo servidor na criação |
| `atualizadaEm` | data e hora | ✔ | ✔ | Atualizado pelo servidor a cada alteração |

### Corpo de criação/atualização

| Campo | Tipo | Obrigatório | Regras de validação | Padrão |
|---|---|:-:|---|---|
| `titulo` | texto | **sim** | não pode ser vazio nem só espaços; de 3 a 100 caracteres (espaços nas pontas são removidos); **único entre tarefas não concluídas**, sem diferenciar maiúsculas (senão 409) | — |
| `descricao` | texto | não | até 500 caracteres. Texto vazio é gravado como `null` | `null` |
| `status` | enum | não | `PENDENTE` \| `EM_ANDAMENTO` \| `CONCLUIDA`; outro valor dá 400 `VALOR_INVALIDO` | `PENDENTE` |
| `prioridade` *(só v2)* | enum | não | `BAIXA` \| `MEDIA` \| `ALTA`; outro valor dá 400 `VALOR_INVALIDO` | criação: `MEDIA`; PUT: **mantém a atual** |
| `dataLimite` | data | não | formato `yyyy-MM-dd`; **na criação**, não pode ser anterior a hoje | `null` |

Campos desconhecidos no JSON são ignorados. `id`, `criadaEm`, `atualizadaEm` e `atrasada` são definidos
pelo servidor e não podem ser enviados.

---

## Versionamento

A versão vai **na URL**.

| Versão | Base | Situação |
|---|---|---|
| v1 | `/api/v1/tarefas` | Estável. O contrato é **congelado**: campos novos não entram aqui |
| v2 | `/api/v2/tarefas` | Atual: prioridade, `atrasada`, paginação, filtros, ordenação e PATCH de status |
| sem versão | `/api/tarefas` | Caminho das unidades anteriores. Responde igual à v1, com `Deprecation: true` |

As duas versões leem e gravam **os mesmos dados**. Uma tarefa criada na v1 aparece na v2 com prioridade `MEDIA`,
e um `PUT` pela v1 **não apaga** a prioridade que foi definida pela v2.

---

## Formato de erro

Toda resposta de erro, em qualquer rota e versão, usa este corpo:

| Campo | Tipo | Sempre? | Descrição |
|---|---|:-:|---|
| `timestamp` | data e hora com fuso | ✔ | Momento do erro |
| `status` | inteiro | ✔ | Mesmo código da resposta HTTP |
| `erro` | texto | ✔ | Nome do status HTTP (`Bad Request`, `Not Found`...) |
| `codigo` | texto | ✔ | **Código estável** para tratar o erro por programa (tabela abaixo) |
| `mensagem` | texto | ✔ | O que deu errado |
| `dica` | texto | ✔ | Como corrigir |
| `caminho` | texto | ✔ | Rota chamada |
| `campos` | lista | — | Só em erros de campo: `{ campo, mensagem, valorRejeitado }`, com **todos** os problemas de uma vez. Valores com mais de 50 caracteres voltam cortados |
| `rastreio` | texto | — | Só em 500: id para localizar o erro no log do servidor |

| `codigo` | HTTP | Significado |
|---|:-:|---|
| `VALIDACAO` | 400 | Regra de campo ou parâmetro violada |
| `VALOR_INVALIDO` | 400 | Valor que não pôde ser convertido: enum desconhecido, data fora do formato, tipo errado no JSON |
| `JSON_INVALIDO` | 400 | Corpo ausente ou JSON malformado |
| `PARAMETRO_INVALIDO` | 400 | Parâmetro de URL com tipo errado (`/tarefas/abc`, `?status=FEITO`) |
| `PARAMETRO_AUSENTE` | 400 | Parâmetro obrigatório não enviado |
| `RECURSO_NAO_ENCONTRADO` | 404 | Não existe tarefa com o id informado |
| `ROTA_NAO_ENCONTRADA` | 404 | O caminho não existe na API |
| `METODO_NAO_PERMITIDO` | 405 | Método HTTP não aceito na rota |
| `CONFLITO` | 409 | Pedido válido, mas conflita com o estado atual |
| `TIPO_DE_MIDIA_NAO_SUPORTADO` | 415 | `Content-Type` diferente de `application/json` |
| `ERRO_INTERNO` | 500 | Falha inesperada. Stack trace e detalhes internos **nunca** são enviados |

---

## v1 — `/api/v1/tarefas`

### GET /api/v1/tarefas

Lista **todas** as tarefas, ordenadas por `id`.

**Parâmetros:** nenhum.

```bash
curl http://localhost:8080/api/v1/tarefas
```

**200 OK.** Lista; pode ser vazia (`[]`).
```json
[
  {
    "id": 1,
    "titulo": "Estudar Spring Boot",
    "descricao": "Capitulo de versionamento",
    "status": "PENDENTE",
    "dataLimite": "2026-12-15",
    "criadaEm": "2026-11-30T22:23:19.3155943",
    "atualizadaEm": "2026-11-30T22:23:19.3155943"
  }
]
```

**Outros códigos:** `500` ([erro interno](#500--erro-interno)).

---

### GET /api/v1/tarefas/{id}

Busca uma tarefa.

| Parâmetro | Em | Tipo | Regras |
|---|---|---|---|
| `id` | caminho | inteiro | obrigatório, > 0 |

```bash
curl http://localhost:8080/api/v1/tarefas/1
```

**200 OK.** Mesmo objeto de um item da listagem.

**400 Bad Request.** Id não numérico:
```json
{
  "timestamp": "2026-11-30T22:08:51-03:00", "status": 400, "erro": "Bad Request",
  "codigo": "PARAMETRO_INVALIDO",
  "mensagem": "Valor 'abc' invalido para o parametro 'id'.",
  "dica": "Esperado um valor do tipo Long.",
  "caminho": "/api/v1/tarefas/abc",
  "campos": [ { "campo": "id", "mensagem": "valor invalido", "valorRejeitado": "abc" } ]
}
```

**400 Bad Request.** Id ≤ 0:
```json
{
  "timestamp": "2026-11-30T22:23:19-03:00", "status": 400, "erro": "Bad Request",
  "codigo": "VALIDACAO",
  "mensagem": "Um ou mais parametros sao invalidos.",
  "dica": "Corrija os parametros listados em 'campos'.",
  "caminho": "/api/v1/tarefas/-5",
  "campos": [ { "campo": "id", "mensagem": "o id deve ser maior que zero", "valorRejeitado": -5 } ]
}
```

**404 Not Found.**
```json
{
  "timestamp": "2026-11-30T22:08:51-03:00", "status": 404, "erro": "Not Found",
  "codigo": "RECURSO_NAO_ENCONTRADO",
  "mensagem": "Tarefa com id 999 nao foi encontrada.",
  "dica": "Confira o id. Use GET na colecao para ver os ids existentes.",
  "caminho": "/api/v1/tarefas/999"
}
```

---

### POST /api/v1/tarefas

Cria uma tarefa. Corpo: [corpo de criação](#corpo-de-criaçãoatualização), sem `prioridade`.

```bash
curl -X POST http://localhost:8080/api/v1/tarefas \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Estudar Spring Boot","descricao":"Capitulo de versionamento","dataLimite":"2026-12-15"}'
```

**201 Created.** Com cabeçalho `Location: http://localhost:8080/api/v1/tarefas/1`.
```json
{
  "id": 1,
  "titulo": "Estudar Spring Boot",
  "descricao": "Capitulo de versionamento",
  "status": "PENDENTE",
  "dataLimite": "2026-12-15",
  "criadaEm": "2026-11-30T22:23:19.3155943",
  "atualizadaEm": "2026-11-30T22:23:19.3155943"
}
```

**400 Bad Request.** Campos inválidos (todos listados juntos):
```json
{
  "timestamp": "2026-11-30T22:23:19-03:00", "status": 400, "erro": "Bad Request",
  "codigo": "VALIDACAO",
  "mensagem": "Um ou mais campos sao invalidos.",
  "dica": "Corrija os campos listados em 'campos' e reenvie.",
  "caminho": "/api/v1/tarefas",
  "campos": [
    { "campo": "descricao", "mensagem": "a descricao deve ter no maximo 500 caracteres",
      "valorRejeitado": "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx... (501 caracteres)" },
    { "campo": "titulo", "mensagem": "o titulo e obrigatorio", "valorRejeitado": "" },
    { "campo": "titulo", "mensagem": "o titulo deve ter entre 3 e 100 caracteres", "valorRejeitado": "" }
  ]
}
```

**400 Bad Request.** Data no passado:
```json
{
  "status": 400, "codigo": "VALIDACAO",
  "mensagem": "Um ou mais campos sao invalidos.",
  "dica": "Informe uma data de hoje em diante, no formato yyyy-MM-dd.",
  "campos": [ { "campo": "dataLimite", "mensagem": "a data limite nao pode estar no passado" } ]
}
```

**400 Bad Request.** Data em formato errado (`"15/12/2026"`):
```json
{
  "status": 400, "codigo": "VALOR_INVALIDO",
  "mensagem": "Valor '15/12/2026' invalido para o campo 'dataLimite'.",
  "dica": "Use o formato yyyy-MM-dd, por exemplo 2026-12-15.",
  "campos": [ { "campo": "dataLimite", "mensagem": "valor invalido", "valorRejeitado": "15/12/2026" } ]
}
```

**400 Bad Request.** Enum desconhecido (`"status": "FEITO"`):
```json
{
  "status": 400, "codigo": "VALOR_INVALIDO",
  "mensagem": "Valor 'FEITO' invalido para o campo 'status'.",
  "dica": "Valores aceitos para 'status': PENDENTE, EM_ANDAMENTO, CONCLUIDA."
}
```

**400 Bad Request.** JSON malformado (`{"titulo": `):
```json
{
  "status": 400, "codigo": "JSON_INVALIDO",
  "mensagem": "O corpo da requisicao esta ausente ou nao e um JSON valido.",
  "dica": "Envie um JSON bem formado, com aspas duplas e sem virgula sobrando."
}
```

**409 Conflict.** Já existe tarefa **não concluída** com o mesmo título:
```json
{
  "timestamp": "2026-11-30T22:08:51-03:00", "status": 409, "erro": "Conflict",
  "codigo": "CONFLITO",
  "mensagem": "Ja existe uma tarefa em aberto com o titulo 'REVISAR'.",
  "dica": "Use outro titulo, ou conclua/exclua a tarefa existente antes.",
  "caminho": "/api/v1/tarefas"
}
```

**415 Unsupported Media Type.**
```json
{
  "status": 415, "codigo": "TIPO_DE_MIDIA_NAO_SUPORTADO",
  "mensagem": "Content-Type 'text/plain;charset=UTF-8' nao e suportado.",
  "dica": "Envie o cabecalho Content-Type: application/json."
}
```

---

### PUT /api/v1/tarefas/{id}

**Substitui** os dados da tarefa: `titulo`, `descricao`, `status` e `dataLimite`.
Campo omitido volta ao padrão (`descricao`/`dataLimite` viram `null`, `status` vira `PENDENTE`).
A `prioridade` (campo da v2) **é preservada**.

| Parâmetro | Em | Tipo | Regras |
|---|---|---|---|
| `id` | caminho | inteiro | obrigatório, > 0 |

```bash
curl -X PUT http://localhost:8080/api/v1/tarefas/1 \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Estudar Spring Boot 4","status":"EM_ANDAMENTO"}'
```

**200 OK.** Tarefa atualizada (`atualizadaEm` muda).
**400**: mesmos casos do POST, exceto data no passado (permitida em PUT, para editar tarefas antigas).
**404**: id inexistente. **409**: título conflita com **outra** tarefa em aberto. **415**: `Content-Type` errado.

---

### DELETE /api/v1/tarefas/{id}

```bash
curl -X DELETE http://localhost:8080/api/v1/tarefas/1
```

**204 No Content.** Sem corpo. **400**: id inválido. **404**: id inexistente.

---

## v2 — `/api/v2/tarefas`

### GET /api/v2/tarefas

Lista **paginada**, com filtros e ordenação.

| Parâmetro | Em | Tipo | Padrão | Regras |
|---|---|---|---|---|
| `status` | query | enum | — | `PENDENTE` \| `EM_ANDAMENTO` \| `CONCLUIDA` |
| `prioridade` | query | enum | — | `BAIXA` \| `MEDIA` \| `ALTA` |
| `pagina` | query | inteiro | `0` | ≥ 0 |
| `tamanho` | query | inteiro | `10` | 1 a 100 |
| `ordenarPor` | query | texto | `id` | `id`, `titulo`, `status`, `prioridade`, `dataLimite`, `criadaEm` |
| `direcao` | query | texto | `ASC` | `ASC` \| `DESC` |

```bash
curl "http://localhost:8080/api/v2/tarefas?prioridade=ALTA&pagina=0&tamanho=5&ordenarPor=dataLimite&direcao=ASC"
```

**200 OK.**
```json
{
  "conteudo": [
    {
      "id": 2,
      "titulo": "Entregar unidade 3",
      "descricao": "Versionamento, erros e Swagger",
      "status": "PENDENTE",
      "prioridade": "ALTA",
      "dataLimite": "2026-12-15",
      "atrasada": false,
      "criadaEm": "2026-11-30T22:23:19.40643",
      "atualizadaEm": "2026-11-30T22:23:19.40643"
    }
  ],
  "pagina": 0,
  "tamanho": 5,
  "totalElementos": 1,
  "totalPaginas": 1,
  "ultima": true
}
```

**400 Bad Request.** `tamanho` fora do limite (`?tamanho=500`):
```json
{
  "status": 400, "codigo": "VALIDACAO",
  "mensagem": "Um ou mais parametros sao invalidos.",
  "campos": [ { "campo": "tamanho", "mensagem": "o tamanho deve ser no maximo 100", "valorRejeitado": 500 } ]
}
```

**400 Bad Request.** Campo de ordenação inexistente (`?ordenarPor=senha`):
```json
{
  "status": 400, "codigo": "VALIDACAO",
  "mensagem": "Um ou mais campos sao invalidos.",
  "dica": "Valores aceitos: criadaEm, dataLimite, id, prioridade, status, titulo.",
  "campos": [ { "campo": "ordenarPor", "mensagem": "nao e possivel ordenar por 'senha'" } ]
}
```

**400 Bad Request.** Filtro com valor desconhecido (`?status=FEITO`):
```json
{
  "status": 400, "codigo": "PARAMETRO_INVALIDO",
  "mensagem": "Valor 'FEITO' invalido para o parametro 'status'.",
  "dica": "Valores aceitos: PENDENTE, EM_ANDAMENTO, CONCLUIDA.",
  "campos": [ { "campo": "status", "mensagem": "valor invalido", "valorRejeitado": "FEITO" } ]
}
```

---

### GET /api/v2/tarefas/{id}

```bash
curl http://localhost:8080/api/v2/tarefas/2
```

**200 OK.** Objeto da v2, com `prioridade` e `atrasada`. **400**: id inválido. **404**: id inexistente.
Os corpos de erro são os mesmos da v1.

---

### POST /api/v2/tarefas

Cria uma tarefa. Corpo: [corpo de criação](#corpo-de-criaçãoatualização), com `prioridade`.

```bash
curl -X POST http://localhost:8080/api/v2/tarefas \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Entregar unidade 3","descricao":"Versionamento, erros e Swagger","prioridade":"ALTA","dataLimite":"2026-12-15"}'
```

**201 Created.** Com cabeçalhos `Location: http://localhost:8080/api/v2/tarefas/2` e `API-Version: 2`.
```json
{
  "id": 2,
  "titulo": "Entregar unidade 3",
  "descricao": "Versionamento, erros e Swagger",
  "status": "PENDENTE",
  "prioridade": "ALTA",
  "dataLimite": "2026-12-15",
  "atrasada": false,
  "criadaEm": "2026-11-30T22:23:19.4064299",
  "atualizadaEm": "2026-11-30T22:23:19.4064299"
}
```

**400 Bad Request.** Prioridade desconhecida (`"prioridade": "URGENTE"`):
```json
{
  "timestamp": "2026-11-30T22:08:51-03:00", "status": 400, "erro": "Bad Request",
  "codigo": "VALOR_INVALIDO",
  "mensagem": "Valor 'URGENTE' invalido para o campo 'prioridade'.",
  "dica": "Valores aceitos para 'prioridade': BAIXA, MEDIA, ALTA.",
  "caminho": "/api/v2/tarefas",
  "campos": [ { "campo": "prioridade", "mensagem": "valor invalido", "valorRejeitado": "URGENTE" } ]
}
```

**Demais erros:** os mesmos do [POST da v1](#post-apiv1tarefas) (400 de campos, data, JSON; 409; 415).

---

### PUT /api/v2/tarefas/{id}

Igual ao PUT da v1, mais o campo `prioridade`. Se `prioridade` vier **omitida ou nula**, a prioridade atual é mantida.

```bash
curl -X PUT http://localhost:8080/api/v2/tarefas/2 \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Entregar unidade 3 revisada","status":"EM_ANDAMENTO"}'
```

**200 OK.** Tarefa atualizada (aqui, `prioridade` continua `ALTA`).
**400**, **404**, **409**, **415**: mesmos casos do PUT da v1.

---

### PATCH /api/v2/tarefas/{id}/status

Troca **só** o status, sem reenviar a tarefa inteira.

| Campo do corpo | Tipo | Obrigatório | Valores |
|---|---|:-:|---|
| `status` | enum | **sim** | `PENDENTE` \| `EM_ANDAMENTO` \| `CONCLUIDA` |

```bash
curl -X PATCH http://localhost:8080/api/v2/tarefas/2/status \
  -H "Content-Type: application/json" \
  -d '{"status":"CONCLUIDA"}'
```

**200 OK.** Tarefa com o novo status.

**400 Bad Request.** `status` ausente:
```json
{
  "status": 400, "codigo": "VALIDACAO",
  "campos": [ { "campo": "status", "mensagem": "o status e obrigatorio" } ]
}
```

**404 Not Found.** Id inexistente.

**409 Conflict.** A tarefa já está nesse status:
```json
{
  "status": 409, "codigo": "CONFLITO",
  "mensagem": "A tarefa 2 ja esta com o status CONCLUIDA.",
  "dica": "Envie um status diferente do atual."
}
```

**409 Conflict.** Reabrir uma tarefa concluída cujo título já está em uso por outra tarefa em aberto: mesmo corpo do título duplicado.

---

### DELETE /api/v2/tarefas/{id}

```bash
curl -X DELETE http://localhost:8080/api/v2/tarefas/2
```

**204 No Content.** **400**: id inválido. **404**: id inexistente.

---

## Erros que valem para qualquer rota

#### 404 — rota inexistente
```bash
curl http://localhost:8080/api/v3/tarefas
```
```json
{
  "status": 404, "codigo": "ROTA_NAO_ENCONTRADA",
  "mensagem": "O caminho '/api/v3/tarefas' nao existe nesta API.",
  "dica": "Use /api/v1/tarefas ou /api/v2/tarefas. Lista completa em /swagger-ui.html."
}
```

#### 405 — método não permitido
```bash
curl -X DELETE http://localhost:8080/api/v1/tarefas
```
Resposta com o cabeçalho `Allow: POST, GET`:
```json
{
  "timestamp": "2026-11-30T22:23:19-03:00", "status": 405, "erro": "Method Not Allowed",
  "codigo": "METODO_NAO_PERMITIDO",
  "mensagem": "O metodo DELETE nao e aceito em '/api/v1/tarefas'.",
  "dica": "Metodos aceitos neste caminho: POST, GET.",
  "caminho": "/api/v1/tarefas"
}
```

#### 500 — erro interno
Qualquer falha não prevista. O detalhe vai **só para o log do servidor**, junto com o mesmo `rastreio`:
```json
{
  "timestamp": "2026-11-30T22:08:51-03:00", "status": 500, "erro": "Internal Server Error",
  "codigo": "ERRO_INTERNO",
  "mensagem": "Ocorreu um erro inesperado no servidor.",
  "dica": "Tente novamente. Se persistir, informe o codigo de rastreio ao suporte.",
  "caminho": "/api/v2/tarefas",
  "rastreio": "3f2a9c1e"
}
```

---

## Matriz endpoint × código de resposta

| Endpoint | 200 | 201 | 204 | 400 | 404 | 405 | 409 | 415 | 500 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| `GET /api/v1/tarefas` | ✔ | | | | | ✔¹ | | | ✔ |
| `GET /api/v1/tarefas/{id}` | ✔ | | | ✔ | ✔ | | | | ✔ |
| `POST /api/v1/tarefas` | | ✔ | | ✔ | | | ✔ | ✔ | ✔ |
| `PUT /api/v1/tarefas/{id}` | ✔ | | | ✔ | ✔ | | ✔ | ✔ | ✔ |
| `DELETE /api/v1/tarefas/{id}` | | | ✔ | ✔ | ✔ | | | | ✔ |
| `GET /api/v2/tarefas` | ✔ | | | ✔ | | ✔¹ | | | ✔ |
| `GET /api/v2/tarefas/{id}` | ✔ | | | ✔ | ✔ | | | | ✔ |
| `POST /api/v2/tarefas` | | ✔ | | ✔ | | | ✔ | ✔ | ✔ |
| `PUT /api/v2/tarefas/{id}` | ✔ | | | ✔ | ✔ | | ✔ | ✔ | ✔ |
| `PATCH /api/v2/tarefas/{id}/status` | ✔ | | | ✔ | ✔ | | ✔ | ✔ | ✔ |
| `DELETE /api/v2/tarefas/{id}` | | | ✔ | ✔ | ✔ | | | | ✔ |

¹ Qualquer método não listado na rota (ex.: `DELETE /api/v1/tarefas`) devolve 405.

Cada célula marcada é coberta por um teste JUnit (`src/test/java/tasks/controller/TarefaApiTest.java`)
e/ou por uma requisição da coleção Postman (`postman/api-tarefas.postman_collection.json`).

---

## Endpoints de documentação

| Rota | Conteúdo |
|---|---|
| `GET /swagger-ui.html` | Swagger UI interativo, com seletor v1/v2 e "Try it out" |
| `GET /v3/api-docs/v1` · `/v3/api-docs/v2` | OpenAPI 3.1 em JSON, por versão |
| `GET /v3/api-docs.yaml/v1` · `/v3/api-docs.yaml/v2` | O mesmo, em YAML |

No Swagger, cada código de erro de cada operação traz **exemplos nomeados** do corpo real
(gerados por `config/ExemplosDeErroOpenApi`), e as respostas documentam os cabeçalhos `API-Version` e `Location`.
