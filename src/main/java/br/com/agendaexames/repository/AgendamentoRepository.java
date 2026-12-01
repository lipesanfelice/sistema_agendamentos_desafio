package br.com.agendaexames.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.StatusAgendamento;

/**
 * Consultas de conflito de horário.
 *
 * Dois intervalos semiabertos [inicio, fim) se sobrepõem quando
 *     existente.inicio < novo.fim  E  existente.fim > novo.inicio
 * As comparações são estritas (< e >, e não <= e >=) de propósito: um exame que termina às 09:15
 * NÃO conflita com outro que começa às 09:15, como o enunciado exige.
 *
 * Agendamentos CANCELADOS não contam. O status vem por parâmetro (e não como texto fixo na query)
 * para que a consulta use o enum do domínio e acompanhe qualquer mudança nele.
 *
 * É a mesma regra das EXCLUDE constraints do banco (tsrange '[)' com &&), que cobrem a concorrência.
 */
public interface AgendamentoRepository extends JpaRepository<Agendamento, Long>, JpaSpecificationExecutor<Agendamento> {

    /**
     * Agenda do dia: mesma consulta do JpaSpecificationExecutor, mas trazendo paciente, sala e tipo de exame
     * no mesmo SELECT (joins), em vez de 3 consultas extras por agendamento da página (N+1).
     * São relações ToOne: cada agendamento continua sendo uma linha só, então LIMIT/OFFSET seguem no banco.
     */
    @Override
    @EntityGraph(attributePaths = { "paciente", "sala", "tipoExame" })
    Page<Agendamento> findAll(@Nullable Specification<Agendamento> spec, Pageable pageable);

    /**
     * Busca por id já trazendo paciente, sala e tipo de exame no mesmo SELECT (joins), para montar a resposta
     * sem consultas extras. "ComRelacoes" é só descrição: o Spring Data deriva a consulta do "ById".
     */
    @EntityGraph(attributePaths = { "paciente", "sala", "tipoExame" })
    Optional<Agendamento> findComRelacoesById(Long id);

    @Query("""
            select a from Agendamento a
            where a.sala.id = :salaId
              and a.status <> :cancelado
              and a.inicio < :fim
              and a.fim > :inicio
            order by a.inicio
            """)
    List<Agendamento> buscarConflitosNaSala(
            @Param("salaId") Long salaId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("cancelado") StatusAgendamento cancelado);

    /** "join fetch a.sala": a mensagem de erro cita a sala do outro exame, sem uma consulta extra por item (N+1). */
    @Query("""
            select a from Agendamento a
            join fetch a.sala
            where a.paciente.id = :pacienteId
              and a.status <> :cancelado
              and a.inicio < :fim
              and a.fim > :inicio
            order by a.inicio
            """)
    List<Agendamento> buscarConflitosDoPaciente(
            @Param("pacienteId") Long pacienteId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("cancelado") StatusAgendamento cancelado);
}
