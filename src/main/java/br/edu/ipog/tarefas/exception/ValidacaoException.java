package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/** 400 — validacao feita no codigo (quando nao da para expressar com anotacao). */
public class ValidacaoException extends ApiException {

    private final String campo;

    public ValidacaoException(String campo, String mensagem, String dica) {
        super(HttpStatus.BAD_REQUEST, "VALIDACAO", mensagem, dica);
        this.campo = campo;
    }

    public String getCampo() { return campo; }
}
