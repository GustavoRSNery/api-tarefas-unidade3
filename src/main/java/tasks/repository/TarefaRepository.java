package tasks.repository;

import tasks.model.Prioridade;
import tasks.model.StatusTarefa;
import tasks.model.Tarefa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TarefaRepository extends JpaRepository<Tarefa, Long> {

    /** Existe outra tarefa NAO concluida com o mesmo titulo (sem diferenciar maiusculas)? */
    @Query("""
            select count(t) > 0 from Tarefa t
            where lower(t.titulo) = lower(:titulo)
              and t.status <> tasks.model.StatusTarefa.CONCLUIDA
              and (:ignorarId is null or t.id <> :ignorarId)
            """)
    boolean existeTituloEmAberto(@Param("titulo") String titulo, @Param("ignorarId") Long ignorarId);

    /** Filtros opcionais da v2: parametro nulo = nao filtra. */
    @Query("""
            select t from Tarefa t
            where (:status is null or t.status = :status)
              and (:prioridade is null or t.prioridade = :prioridade)
            """)
    Page<Tarefa> buscar(@Param("status") StatusTarefa status,
                        @Param("prioridade") Prioridade prioridade,
                        Pageable pageable);
}
