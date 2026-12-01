package br.edu.ipog.tarefas.service;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;

import java.time.LocalDate;

/**
 * Entrada da camada de servico, independente da versao da API.
 * Cada versao de controlador converte o seu DTO para este formato.
 * {@code prioridade} nula = manter a atual (ou MEDIA na criacao) — e assim que a v1,
 * que nao conhece prioridade, convive com a v2 sem apagar o dado.
 */
public record DadosTarefa(
        String titulo,
        String descricao,
        StatusTarefa status,
        Prioridade prioridade,
        LocalDate dataLimite) {
}
