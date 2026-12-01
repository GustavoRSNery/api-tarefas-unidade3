package br.edu.ipog.tarefas.service;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;

import java.time.LocalDate;

/**
 * Entrada da camada de serviço, independente da versão da API.
 * Cada versão de controlador converte o seu DTO para este formato.
 * {@code prioridade} nula = manter a atual (ou MEDIA na criação) — é assim que a v1,
 * que não conhece prioridade, convive com a v2 sem apagar o dado.
 */
public record DadosTarefa(
        String titulo,
        String descricao,
        StatusTarefa status,
        Prioridade prioridade,
        LocalDate dataLimite) {
}
