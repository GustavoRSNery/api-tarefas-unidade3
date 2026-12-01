package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/** 409 — a requisicao e valida, mas conflita com o estado atual (ex.: titulo duplicado). */
public class RegraDeNegocioException extends ApiException {

    public RegraDeNegocioException(String mensagem, String dica) {
        super(HttpStatus.CONFLICT, "CONFLITO", mensagem, dica);
    }
}
