package br.edu.ipog.tarefas.exception;

import org.springframework.http.HttpStatus;

/**
 * Base das excecoes de negocio da API. Cada subclasse ja carrega
 * o status HTTP, um codigo estavel (para o cliente tratar por programa)
 * e uma dica de como corrigir — o {@link GlobalExceptionHandler} so formata.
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
