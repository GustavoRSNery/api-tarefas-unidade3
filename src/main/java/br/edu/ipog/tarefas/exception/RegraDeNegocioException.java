package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/** 409 — a requisição é válida, mas conflita com o estado atual (ex.: título duplicado). */
public class RegraDeNegocioException extends ApiException {

    public RegraDeNegocioException(String mensagem, String dica) {
        super(HttpStatus.CONFLICT, "CONFLITO", mensagem, dica);
    }
}
