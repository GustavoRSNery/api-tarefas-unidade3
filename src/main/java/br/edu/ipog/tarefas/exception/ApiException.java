package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/**
 * Base das exceções de negócio da API. Cada subclasse já carrega
 * o status HTTP, um código estável (para o cliente tratar por programa)
 * e uma dica de como corrigir — o {@link GlobalExceptionHandler} só formata.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;
    private final String dica;

    protected ApiException(HttpStatus status, String codigo, String mensagem, String dica) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
        this.dica = dica;
    }

    public HttpStatus getStatus() { return status; }
    public String getCodigo() { return codigo; }
    public String getDica() { return dica; }
}
