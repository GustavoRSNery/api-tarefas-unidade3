package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/** 404 — o recurso pedido nao existe. */
public class RecursoNaoEncontradoException extends ApiException {

    public RecursoNaoEncontradoException(String recurso, Long id) {
        super(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO",
                recurso + " com id " + id + " nao foi encontrada.",
                "Confira o id. Use GET na colecao para ver os ids existentes.");
    }
}
